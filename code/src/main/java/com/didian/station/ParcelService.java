package com.didian.station;

import com.didian.common.AuditService;
import com.didian.common.BizException;
import com.didian.common.ErrorCode;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.web.multipart.MultipartFile;

import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;

/**
 * 驿站与仓配业务骨架（03 §2.3 (15)–(19)）。
 * A 端接管的 I-24 最小核销实现（CN-055）：人工/取件码核销、库位 CLEANING、状态流水；
 * 取件码随机生成/失败限流/任务 TAKEN 联动仍待 B 审核完善。
 */
@Service
public class ParcelService {

    private final ParcelMapper m;
    private final SlotMapper slots;
    private final AuditService audit;

    public ParcelService(ParcelMapper m, SlotMapper slots, AuditService audit) {
        this.m = m;
        this.slots = slots;
        this.audit = audit;
    }

    /** (15) 单条入库：件型只能是 M/L/F；M ≤10 kg、L ≤25 kg、F ≤25 kg；普通小件不收（转驿站自提）。 */
    @Transactional
    public Long inbound(Parcel p) {
        if (!"M".equals(p.sizeTier) && !"L".equals(p.sizeTier) && !"F".equals(p.sizeTier)) {
            throw new BizException(ErrorCode.BAD_PARAM, "只收中件/大件/易损件（M/L/F）");
        }
        if (p.weightKg != null) {
            double max = "M".equals(p.sizeTier) ? 10.0 : 25.0;
            if (p.weightKg.doubleValue() > max) {
                throw new BizException(ErrorCode.BAD_PARAM, "重量超过" + p.sizeTier + "件上限 " + (int) max + "kg");
            }
        }
        m.inbound(p);
        return p.id;
    }

    /** (15) 推荐空闲库位（无空闲返回 null）。 */
    public Slot recommendSlot(long stationId) {
        return slots.findFree(stationId);
    }

    /** (17) 上架：占库位（条件更新，影响 0 行 → 3001）+ 更新包裹 + 写取件码哈希（同事务）。 */
    @Transactional
    public void shelf(long parcelId, long slotId) {
        if (m.occupySlot(slotId, parcelId) == 0) {
            throw new BizException(ErrorCode.SLOT_OCCUPIED, "库位已被占用，请重新选择或推荐");
        }
        // TODO(I-23): 取件码生成应为 6 位随机并加盐哈希，此处骨架固定 123456 占位
        m.shelved(parcelId, slotId, Util.hash("123456"));
    }

    /** (16) CSV 批量导入到站清单。 */
    public Map<String, Object> importCsv(MultipartFile file, long stationId) {
        throw new BizException(ErrorCode.SYSTEM_ERROR, "TODO(I-21): CSV 批量导入与错误清单");
    }

    /** (18) 取件码查询。 */
    public Map<String, Object> queryCode(String waybillNo) {
        throw new BizException(ErrorCode.SYSTEM_ERROR, "TODO(I-23): 取件码查询");
    }

    /** (18) 核销取件：取件码或人工（运单后 4 位 + 手机尾号）；包裹 PICKED + 库位 CLEANING + 流水（同事务）。 */
    @Transactional
    public Map<String, Object> pickup(PickupDTO d, long stationId, long operatorId) {
        if (d == null) throw new BizException(ErrorCode.BAD_PARAM, "核销参数不能为空");
        boolean manualTail = hasText(d.waybillTail) || hasText(d.phoneTail);
        boolean hasCode = hasText(d.code);
        if (!hasCode && !manualTail) throw new BizException(ErrorCode.BAD_PARAM, "请提供取件码或人工核销信息");
        if (stationId <= 0) throw new BizException(ErrorCode.BAD_PARAM, "站点 ID 无效");
        Parcel parcel;
        boolean byManual;
        if (hasCode) {
            byManual = false;
            if (hasText(d.waybillNo)) {
                parcel = m.byWaybillNo(d.waybillNo);
                if (parcel == null || parcel.stationId == null || parcel.stationId != stationId
                        || !Util.hash(d.code).equals(parcel.pickupCodeHash)) {
                    throw new BizException(ErrorCode.PICKUP_CODE_WRONG, "取件码错误或包裹不在本站点");
                }
            } else {
                parcel = m.findPickableByCodeHash(stationId, Util.hash(d.code));
                if (parcel == null) throw new BizException(ErrorCode.PICKUP_CODE_WRONG, "取件码错误或包裹不存在");
            }
        } else {
            if (!hasText(d.waybillTail) || !hasText(d.phoneTail)) {
                throw new BizException(ErrorCode.BAD_PARAM, "人工核销需同时提供运单后 4 位与手机尾号");
            }
            byManual = true;
            parcel = m.findByTails(stationId, d.waybillTail, d.phoneTail);
            if (parcel == null) throw new BizException(ErrorCode.PICKUP_CODE_WRONG, "核销信息不匹配");
        }
        String fromStatus = parcel.status;
        if (!"SHELVED".equals(fromStatus) && !"WAITING".equals(fromStatus)) {
            throw new BizException(ErrorCode.STATE_NOT_ALLOWED, "包裹当前状态不可核销");
        }
        if (m.pickup(parcel.id, fromStatus) == 0) {
            throw new BizException(ErrorCode.STATE_NOT_ALLOWED, "包裹状态已变化，请刷新");
        }
        if (parcel.slotId != null && m.releaseSlot(parcel.slotId, parcel.id) == 0) {
            throw new BizException(ErrorCode.STATE_NOT_ALLOWED, "库位状态异常，无法核销");
        }
        audit.flow("PARCEL", parcel.id, fromStatus, "PICKED", operatorId, byManual ? "MANUAL" : "CODE");
        Slot slot = parcel.slotId == null ? null : slots.byId(parcel.slotId);
        Map<String, Object> result = new LinkedHashMap<>();
        result.put("parcelId", parcel.id);
        result.put("slotCode", slot == null ? null : String.format("%s-%02d-%02d", slot.shelfNo, slot.layerNo, slot.positionNo));
        return result;
    }

    /** (19) 滞留清单。 */
    public List<Parcel> overdue(long stationId) {
        throw new BizException(ErrorCode.SYSTEM_ERROR, "TODO(I-25): 滞留清单（3 天催取 / 7 天退回）");
    }

    /** (19) 退回。 */
    public void returnParcel(long id) {
        throw new BizException(ErrorCode.SYSTEM_ERROR, "TODO(I-25): 退回登记");
    }

    private static boolean hasText(String s) {
        return s != null && !s.isBlank();
    }

    static class Util {
        static String hash(String s) {
            return Integer.toHexString(s.hashCode());
        }
    }
}
