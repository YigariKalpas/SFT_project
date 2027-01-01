package com.didian.station;

import com.didian.common.BizException;
import com.didian.common.ErrorCode;
import com.didian.common.Result;
import com.didian.user.CurrentUser;
import com.didian.user.User;
import com.didian.user.UserMapper;
import jakarta.validation.Valid;
import org.springframework.web.bind.annotation.*;
import org.springframework.web.multipart.MultipartFile;

import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;

/**
 * 驿站与仓配接口（03 §2.3 (15)–(19)）。
 * 骨架：入库 / 上架 可运行；导入、取件码、核销、滞留为 TODO 占位。
 */
@RestController
@RequestMapping("/api/parcel")
public class ParcelController {

    private final ParcelService svc;
    private final SlotMapper slots;
    private final CurrentUser current;
    private final UserMapper users;

    public ParcelController(ParcelService svc, SlotMapper slots, CurrentUser current, UserMapper users) {
        this.svc = svc;
        this.slots = slots;
        this.current = current;
        this.users = users;
    }

    /** (15) 包裹入库 → { parcelId, recommendSlot } */
    @PostMapping
    public Result<Map<String, Object>> inbound(@Valid @RequestBody ParcelInboundDTO d) {
        Long id = svc.inbound(toParcel(d));
        Slot rec = svc.recommendSlot(d.stationId);
        Map<String, Object> m = new LinkedHashMap<>();
        m.put("parcelId", id);
        m.put("recommendSlot", rec == null ? null : rec.id);
        return Result.ok(m);
    }

    /** (16) 批量导入到站清单（multipart） → { success, failed, errorFile } */
    @PostMapping("/import")
    public Result<Map<String, Object>> importCsv(@RequestParam("file") MultipartFile file,
                                                 @RequestParam long stationId) {
        return Result.ok(svc.importCsv(file, stationId));
    }

    /** (17) 上架（占用库位） → { slotCode } */
    @PostMapping("/{id}/shelf")
    public Result<Map<String, Object>> shelf(@PathVariable long id, @Valid @RequestBody ShelfDTO d) {
        svc.shelf(id, d.slotId);
        Slot s = slots.byId(d.slotId);
        Map<String, Object> m = new LinkedHashMap<>();
        if (s != null) {
            m.put("slotCode", String.format("%s-%02d-%02d", s.shelfNo, s.layerNo, s.positionNo));
        } else {
            m.put("slotCode", null);
        }
        return Result.ok(m);
    }

    /** (18) 取件码查询 → { parcelId, slotCode } */
    @GetMapping("/code")
    public Result<Map<String, Object>> code(@RequestParam String waybillNo) {
        return Result.ok(svc.queryCode(waybillNo));
    }

    /** (18) 核销取件 → { parcelId, slotCode }（A 端接管的最小实现，CN-055） */
    @PostMapping("/pickup")
    public Result<Map<String, Object>> pickup(@Valid @RequestBody PickupDTO d,
                                              @RequestParam(required = false, defaultValue = "0") long stationId) {
        long operatorId = current.require("STATION", "ADMIN");
        User user = users.byId(operatorId);
        long effectiveStation = user != null && user.stationId != null ? user.stationId : stationId;
        if (effectiveStation <= 0) throw new BizException(ErrorCode.BAD_PARAM, "站点 ID 无效");
        return Result.ok(svc.pickup(d, effectiveStation, operatorId));
    }

    /** (19) 滞留清单 */
    @GetMapping("/overdue")
    public Result<List<Parcel>> overdue(@RequestParam(required = false, defaultValue = "0") long stationId) {
        return Result.ok(svc.overdue(stationId));
    }

    /** (19) 退回 → true */
    @PostMapping("/{id}/return")
    public Result<Boolean> returnParcel(@PathVariable long id) {
        svc.returnParcel(id);
        return Result.ok(true);
    }

    private static Parcel toParcel(ParcelInboundDTO d) {
        Parcel p = new Parcel();
        p.waybillNo = d.waybillNo;
        p.stationId = d.stationId;
        p.receiverTail = d.receiverTail;
        p.sizeTier = d.sizeTier;
        p.weightKg = d.weightKg;
        p.dimensionCm = d.dimensionCm;
        p.fragile = Boolean.TRUE.equals(d.fragile);
        p.protectLevel = d.protectLevel == null ? 0 : d.protectLevel;
        return p;
    }
}
