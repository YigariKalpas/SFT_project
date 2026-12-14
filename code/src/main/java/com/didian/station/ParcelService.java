package com.didian.station;
import com.didian.common.BizException; import org.springframework.stereotype.Service; import org.springframework.transaction.annotation.Transactional;
@Service public class ParcelService { private final ParcelMapper m; public ParcelService(ParcelMapper m){this.m=m;}
 @Transactional public Long inbound(Parcel p){
  if(!"M".equals(p.sizeTier)&&!"L".equals(p.sizeTier)&&!"F".equals(p.sizeTier)) throw new BizException(3001,"只收中件/大件/易损件");
  if(p.weightKg!=null&&p.weightKg.doubleValue()>25) throw new BizException(3001,"重量超 25kg");
  m.inbound(p); return p.id;
 }
 @Transactional public void shelf(long parcelId,long slotId){ if(m.occupySlot(slotId,parcelId)==0) throw new BizException(3001,"库位已被占用"); m.shelved(parcelId,slotId,Util.hash("123456")); }
 static class Util{ static String hash(String s){ return Integer.toHexString(s.hashCode()); } }
}
