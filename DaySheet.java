package coop.dhenugiri.pricing;

import java.math.BigDecimal;
import java.util.ArrayList;
import java.util.List;
import java.util.SortedMap;
import java.util.TreeMap;
import java.util.HashSet;
import java.util.Set;

public final class DaySheet {
    public record FarmerTotal(String farmerId, BigDecimal paidLitres, BigDecimal amount) {}
    private final String centreId, date;
    private final List<PricedSlip> lines;
    private DaySheet(String centreId, String date, List<PricedSlip> lines) {
        this.centreId = centreId; this.date = date; this.lines = List.copyOf(lines);
    }
    public static DaySheet build(String centreId, String date, List<RawSlip> slips, SlipPricer pricer) {
        List<PricedSlip> result = new ArrayList<>(); Set<String> seen = new HashSet<>();
        for (RawSlip raw : slips) {
            String no = raw.slipNo() == null ? "" : raw.slipNo().trim();
            if (!seen.add(no)) result.add(PricedSlip.duplicate(raw)); else result.add(pricer.price(raw));
        }
        return new DaySheet(centreId, date, result);
    }
    public String centreId() { return centreId; }
    public String date() { return date; }
    public List<PricedSlip> lines() { return lines; }
    public String summaryLine() {
        int paid=0, rejected=0, duplicates=0; BigDecimal litres=BigDecimal.ZERO, amount=BigDecimal.ZERO;
        for (PricedSlip p : lines) {
            if (p.status().isPaid()) { paid++; litres=litres.add(p.litres()); amount=amount.add(p.amount()); }
            else if (p.status()==SlipStatus.DUPLICATE) duplicates++; else if (p.status().isRejected()) rejected++;
        }
        return String.format("centre=%s date=%s slips=%d paid=%d rejected=%d duplicates=%d litres=%s amount=%s", centreId,date,lines.size(),paid,rejected,duplicates,litres.setScale(1,java.math.RoundingMode.HALF_UP).toPlainString(),amount.setScale(2,java.math.RoundingMode.HALF_UP).toPlainString());
    }
    public SortedMap<String, FarmerTotal> farmerTotals() {
        class Tot { BigDecimal l=BigDecimal.ZERO, a=BigDecimal.ZERO; }
        SortedMap<String,Tot> sums=new TreeMap<>();
        for (PricedSlip p:lines) {
            String id=p.farmerId(); if(id==null) { id=p.raw().farmerId()==null?"":p.raw().farmerId().trim().toUpperCase(); }
            if (!id.matches("F-\\d{4}")) continue;
            Tot t=sums.computeIfAbsent(id,k->new Tot());
            if(p.status().isPaid()){t.l=t.l.add(p.litres());t.a=t.a.add(p.amount());}
        }
        SortedMap<String,FarmerTotal> out=new TreeMap<>();
        sums.forEach((id,t)->out.put(id,new FarmerTotal(id,t.l.setScale(1,java.math.RoundingMode.HALF_UP),t.a.setScale(2,java.math.RoundingMode.HALF_UP))));
        return out;
    }
}
