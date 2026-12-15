package com.didian.station;

import com.didian.common.BizException;
import com.didian.common.ErrorCode;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.web.multipart.MultipartFile;

import java.util.List;
import java.util.Map;

/**
 * 驿站与仓配业务骨架（03 §2.3 (15)–(19)）。
 * inbound / shelf 已可按骨架规则运行；import / 取件码 / 核销 / 滞留为 TODO 占位。
 */
@Service
public class ParcelService {

    private final ParcelMapper m;
    private final SlotMapper slots;

    public ParcelService(ParcelMapper m, SlotMapper slots) {
        this.m = m;
        this.slots = slots;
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

    /** (18) 核销取件（扫码/人工）：包裹 PICKED + 库位释放（同事务）。 */
    public Long pickup(PickupDTO d, long stationId) {
        throw new BizException(ErrorCode.SYSTEM_ERROR, "TODO(I-24): 取件核销（取件码校验 + 失败限流 + 库位释放）");
    }

    /** (19) 滞留清单。 */
    public List<Parcel> overdue(long stationId) {
        throw new BizException(ErrorCode.SYSTEM_ERROR, "TODO(I-25): 滞留清单（3 天催取 / 7 天退回）");
    }

    /** (19) 退回。 */
    public void returnParcel(long id) {
        throw new BizException(ErrorCode.SYSTEM_ERROR, "TODO(I-25): 退回登记");
    }

    static class Util {
        static String hash(String s) {
            return Integer.toHexString(s.hashCode());
        }
    }
}
