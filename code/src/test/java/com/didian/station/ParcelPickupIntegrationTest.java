package com.didian.station;

import com.didian.common.BizException;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.jdbc.core.JdbcTemplate;
import org.springframework.test.context.ActiveProfiles;
import org.springframework.transaction.annotation.Transactional;

import java.util.Map;

import static org.junit.jupiter.api.Assertions.*;

@SpringBootTest(webEnvironment = SpringBootTest.WebEnvironment.NONE, properties = {
        "spring.datasource.url=jdbc:h2:mem:i24_pickup;MODE=MySQL;DATABASE_TO_LOWER=TRUE;DB_CLOSE_DELAY=-1;NON_KEYWORDS=USER,DAY,VALUE,KEY,YEAR,MONTH,TYPE,ROW"
})
@ActiveProfiles("h2")
@Transactional
class ParcelPickupIntegrationTest {
    @Autowired ParcelService service;
    @Autowired JdbcTemplate jdbc;

    private void fixture(long id, String waybill, String receiverTail, String tier) {
        jdbc.update("insert into slot(id,station_id,shelf_no,layer_no,position_no,status) values(?,1,'A',1,1,'FREE')", id);
        jdbc.update("insert into parcel(id,waybill_no,station_id,receiver_tail,size_tier,weight_kg,status) "
                + "values(?,?,1,?,?,1.0,'INBOUND')", id, waybill, receiverTail, tier);
        service.shelf(id, id);
    }

    @Test
    void manualPickupMakesPickedCleaningAndFlow() {
        fixture(71001L, "I24-9901", "8801", "M");
        PickupDTO dto = new PickupDTO();
        dto.waybillTail = "9901";
        dto.phoneTail = "8801";
        Map<String, Object> result = service.pickup(dto, 1L, 2L);
        assertEquals(71001L, ((Number) result.get("parcelId")).longValue());
        assertEquals("A-01-01", result.get("slotCode"));
        assertEquals("PICKED", jdbc.queryForObject("select status from parcel where id=71001", String.class));
        assertNotNull(jdbc.queryForObject("select picked_at from parcel where id=71001", Object.class));
        assertEquals("CLEANING", jdbc.queryForObject("select status from slot where id=71001", String.class));
        assertNull(jdbc.queryForObject("select parcel_id from slot where id=71001", Long.class));
        assertEquals(1, jdbc.queryForObject("""
                select count(*) from status_flow where biz_type='PARCEL' and biz_id=71001
                and from_status='SHELVED' and to_status='PICKED' and operator='2' and reason='MANUAL'
                """, Integer.class));

        BizException again = assertThrows(BizException.class, () -> service.pickup(dto, 1L, 2L));
        assertEquals(2002, again.code);
    }

    @Test
    void codePickupUsesPlaceholderHashAndWritesCodeFlow() {
        fixture(71002L, "I24-9902", "8802", "L");
        PickupDTO dto = new PickupDTO();
        dto.code = "123456";
        Map<String, Object> result = service.pickup(dto, 1L, 2L);
        assertEquals(71002L, ((Number) result.get("parcelId")).longValue());
        assertEquals(1, jdbc.queryForObject("""
                select count(*) from status_flow where biz_type='PARCEL' and biz_id=71002
                and to_status='PICKED' and operator='2' and reason='CODE'
                """, Integer.class));
    }

    @Test
    void wrongCodeDoesNotChangeParcelOrWriteFlow() {
        fixture(71003L, "I24-9903", "8803", "F");
        PickupDTO dto = new PickupDTO();
        dto.code = "000000";
        BizException ex = assertThrows(BizException.class, () -> service.pickup(dto, 1L, 2L));
        assertEquals(3002, ex.code);
        assertEquals("SHELVED", jdbc.queryForObject("select status from parcel where id=71003", String.class));
        assertEquals(0, jdbc.queryForObject("select count(*) from status_flow where biz_id=71003", Integer.class));
    }
}
