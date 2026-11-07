package com.example.website_maytinh.service;
import com.example.website_maytinh.dto.BuildPcDto.*;
import java.util.*;
import java.math.BigDecimal;
public final class BuildPcRules {
private BuildPcRules() {}
    // Pure business rules, independently testable without a database.
    public static Quote evaluate(List<Line> lines) {
        List<Check> checks=new ArrayList<>(); Map<Integer,Component> by=new HashMap<>();
        BigDecimal total=BigDecimal.ZERO;
        for(Line l:lines) {
            if(BuildPcCatalogPolicy.core(l.product().categoryId())) by.put(l.product().categoryId(),l.product()); total=total.add(l.subtotal());
            if(l.quantity()>l.product().stock()) checks.add(new Check("error",l.product().name()+": không đủ tồn kho."));
        }
        compare(by,7,8,"Socket","CPU và Mainboard khác Socket.", checks);
        compare(by,8,10,"Chuẩn RAM","RAM không đúng chuẩn Mainboard.", checks);
        if(by.containsKey(15)&&by.containsKey(16)) checks.add(new Check("error","Chỉ chọn một loại tản nhiệt CPU: khí hoặc AIO."));
        List<String> missing=new ArrayList<>();
        for(int c:List.of(7,8,10,13,14)) if(!by.containsKey(c)) missing.add(Map.of(7,"CPU",8,"Mainboard",10,"RAM",13,"Nguồn",14,"Vỏ máy").get(c));
        if(!by.containsKey(11)&&!by.containsKey(12)) missing.add("Ổ cứng");
        if(!missing.isEmpty()) checks.add(new Check("warning","Chưa chọn: "+String.join(", ",missing)+"."));
        Integer watts=null;
        if(by.containsKey(7)) {
            Integer cpu=watts(by.get(7),"TDP");
            // Keep a missing VGA TDP as null. A ternary with primitive 0
            // would unbox the nullable Integer and throw NullPointerException.
            Integer gpu=Integer.valueOf(0);
            if(by.containsKey(9)) gpu=watts(by.get(9),"TDP");
            if(cpu!=null && gpu!=null) {
                watts=(int)(Math.ceil((cpu+gpu+100)*1.3/50)*50);
                Integer psu=by.containsKey(13)?watts(by.get(13),"Công suất"):null;
                if(by.containsKey(13) && psu==null) checks.add(new Check("warning","Nguồn chưa có thông số Công suất để kiểm tra."));
                else if(psu!=null && psu<watts) checks.add(new Check("error","Nguồn dưới mức khuyến nghị "+watts+" W (ước tính TDP + 100 W, dự phòng 30%)."));
            } else checks.add(new Check("warning","Thiếu TDP của CPU/VGA: chưa thể ước tính công suất nguồn."));
        }
        BuildPcAdvancedRules.check(lines, checks);
        checks.add(new Check("info","Kiểm tra dựa trên thông số đã nhập; cần đối chiếu tài liệu hãng về lane chia sẻ, adapter và khoảng hở khi lắp thực tế."));
        return new Quote(lines,total,checks,watts,checks.stream().anyMatch(c->c.level().equals("error")));
    }
    /** Compare against the configuration with this slot removed, so an old conflict
     * in the same slot cannot hide the same conflict in its replacement. */
    public static List<Check> newErrors(List<Line> current, Component candidate) {
        if (!BuildPcCatalogPolicy.core(candidate.categoryId())) return List.of();
        List<Line> base=current.stream().filter(l->!candidate.categoryId().equals(l.product().categoryId())).toList();
        Set<String> unrelated=new HashSet<>();
        evaluate(base).checks().stream().filter(c->c.level().equals("error")).forEach(c->unrelated.add(c.message()));
        List<Line> changed=new ArrayList<>(base);
        changed.add(new Line(candidate,1,candidate.price()));
        return evaluate(changed).checks().stream().filter(c->c.level().equals("error")&&!unrelated.contains(c.message())).toList();
    }

    private static String normalized(String s) {return s==null?"":s.replaceAll("\\s+","").toUpperCase(Locale.ROOT);}
    private static void compare(Map<Integer,Component> by,int a,int b,String key,String message,List<Check> out) {
        if(!by.containsKey(a)||!by.containsKey(b))return;
        String x=normalized(by.get(a).specs().get(key)),y=normalized(by.get(b).specs().get(key));
        if(x.isEmpty()||y.isEmpty())out.add(new Check("warning","Thiếu thông số "+key+": chưa thể xác minh tương thích."));
        else if(!x.equals(y))out.add(new Check("error",message));
        else out.add(new Check("success",key+" tương thích: "+by.get(a).specs().get(key)));
    }
    private static Integer watts(Component c,String key) {
        String value=c.specs().get(key);
        if(value==null || !value.trim().matches("(?i)[0-9]{1,4}(\\.[0-9]+)?\\s*W?"))return null;
        double n=Double.parseDouble(value.replaceAll("[^0-9.]",""));
        return n>0?(int)Math.ceil(n):null;
    }
}
