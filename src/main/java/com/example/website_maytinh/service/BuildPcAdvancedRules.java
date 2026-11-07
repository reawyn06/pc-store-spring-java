package com.example.website_maytinh.service;

import com.example.website_maytinh.dto.BuildPcDto.*;
import java.util.*;
import java.util.regex.*;

/** Deterministic checks against catalog specifications. Missing/invalid data is never a pass. */
public final class BuildPcAdvancedRules {
    private BuildPcAdvancedRules() {}
    public static void check(List<Line> lines, List<Check> out) {
        Map<Integer,Line> by=new HashMap<>();
        lines.stream().filter(l->BuildPcCatalogPolicy.core(l.product().categoryId())).forEach(l->by.put(l.product().categoryId(),l));
        Component cpu=p(by,7), main=p(by,8), ram=p(by,10), gpu=p(by,9), psu=p(by,13), box=p(by,14);
        Component air=p(by,15), aio=p(by,16), cooler=air!=null?air:aio;
        if(cpu!=null && main!=null) {
            supports(out,main,"CPU hỗ trợ",cpu.sku(),"Danh sách CPU hỗ trợ của Mainboard");
            String ready=spec(main,"CPU sẵn sàng với BIOS hiện tại");
            if(ready==null || !tokens(ready).contains(norm(cpu.sku()))) warn(out,"BIOS: chưa xác nhận phiên bản hiện tại hỗ trợ CPU này; cần đối chiếu CPU Support List của hãng.");
            else ok(out,"BIOS hiện tại đã được khai báo hỗ trợ CPU này.");
        }
        if(ram!=null && main!=null) {
            Double sticks=number(ram,"Số thanh mỗi bộ",""), capacity=number(ram,"Dung lượng mỗi bộ","GB");
            int qty=by.get(10).quantity();
            limit(out,sticks==null?null:sticks*qty,number(main,"Số khe RAM",""),"Số thanh RAM vượt số khe Mainboard.","Số thanh RAM / số khe");
            limit(out,capacity==null?null:capacity*qty,number(main,"RAM tối đa","GB"),"Dung lượng RAM vượt giới hạn Mainboard.","Dung lượng RAM / Mainboard");
            if(cpu!=null) limit(out,capacity==null?null:capacity*qty,number(cpu,"RAM tối đa","GB"),"Dung lượng RAM vượt giới hạn CPU.","Dung lượng RAM / CPU");
        }
        if(main!=null && box!=null) supports(out,box,"Mainboard hỗ trợ",spec(main,"Form factor"),"Kích thước Mainboard / Case");
        if(cooler!=null && cpu!=null) supports(out,cooler,"Socket hỗ trợ",spec(cpu,"Socket"),"Socket tản nhiệt / CPU");
        if(air!=null && box!=null) limit(out,number(air,"Chiều cao","mm"),number(box,"Chiều cao tản tối đa","mm"),"Tản khí cao hơn giới hạn của Case.","Chiều cao tản khí / Case");
        if(aio!=null && box!=null) supports(out,box,"Radiator hỗ trợ",spec(aio,"Kích thước radiator"),"Radiator AIO / Case");
        if(gpu!=null && box!=null) {
            limit(out,number(gpu,"Chiều dài","mm"),number(box,"Chiều dài VGA tối đa","mm"),"VGA dài hơn giới hạn của Case.","Chiều dài VGA / Case");
            limit(out,number(gpu,"Số slot chiếm dụng",""),number(box,"Số slot mở rộng",""),"VGA chiếm nhiều slot hơn Case hỗ trợ.","Độ dày VGA / Case");
            if(aio!=null) limit(out,number(gpu,"Chiều dài","mm"),number(box,"Chiều dài VGA khi lắp radiator","mm"),"VGA không đủ khoảng hở khi Case lắp radiator theo cấu hình đã khai báo.","Khoảng hở VGA khi lắp AIO");
        }
        if(psu!=null && box!=null) {
            supports(out,box,"Nguồn hỗ trợ",spec(psu,"Form factor"),"Chuẩn PSU / Case");
            limit(out,number(psu,"Chiều dài","mm"),number(box,"Chiều dài nguồn tối đa","mm"),"Nguồn dài hơn khoang nguồn của Case.","Chiều dài PSU / Case");
        }
        if(gpu!=null && main!=null) limit(out,1d,number(main,"Khe PCIe x16",""),"Mainboard không có khe PCIe x16 cho VGA.","Khe VGA trên Mainboard");
        if(psu!=null && gpu!=null) {
            for(String connector:List.of("PCIe 6-pin","PCIe 8-pin","12V-2x6 / 12VHPWR"))
                limit(out,number(gpu,"Yêu cầu "+connector,""),number(psu,"Số đầu "+connector,""),"Nguồn thiếu đầu "+connector+" cho VGA.","Đầu cấp nguồn "+connector);
            limit(out,number(gpu,"Nguồn khuyến nghị","W"),number(psu,"Công suất","W"),"Nguồn thấp hơn mức VGA khuyến nghị.","Công suất nguồn theo VGA");
        }
        if(psu!=null && main!=null) limit(out,number(main,"Yêu cầu EPS 8-pin",""),number(psu,"Số đầu EPS 8-pin",""),"Nguồn thiếu đầu EPS 8-pin cho Mainboard.","Đầu cấp nguồn CPU EPS");
        storage(by,out);
        if(cpu!=null && gpu==null) {
            String integrated=norm(spec(cpu,"Đồ họa tích hợp"));
            if(Set.of("KHÔNG","NO","FALSE","0").contains(integrated)) error(out,"CPU không có đồ họa tích hợp: cần chọn VGA rời.");
            else if(Set.of("CÓ","YES","TRUE","1").contains(integrated)) {
                if(main!=null) {
                    Double ports=number(main,"Số cổng xuất hình","");
                    if(ports==null) warn(out,"CPU có đồ họa tích hợp; chưa xác minh cổng xuất hình trên Mainboard.");
                    else limit(out,1d,ports,"Mainboard không có cổng xuất hình cho đồ họa tích hợp.","Cổng xuất hình Mainboard");
                }
            } else warn(out,"Chưa có dữ liệu đồ họa tích hợp của CPU; cần xác minh hoặc chọn VGA rời.");
        }
        if(cpu!=null && cooler==null && !Set.of("CÓ","YES","TRUE","1").contains(norm(spec(cpu,"Kèm tản nhiệt"))))
            warn(out,"Chưa chọn tản nhiệt CPU và chưa xác nhận CPU có tản đi kèm.");
    }
    private static void storage(Map<Integer,Line> by,List<Check> out) {
        Component main=p(by,8),box=p(by,14);int sata=0,m2=0,bay25=0,bay35=0;
        for(int cat:List.of(11,12)) {
            Component disk=p(by,cat);if(disk==null)continue;int qty=by.get(cat).quantity();
            String protocol=norm(spec(disk,"Giao tiếp")),form=norm(spec(disk,"Form factor"));
            if(protocol.equals("SATA"))sata+=qty;
            else if(!protocol.equals("NVME")) {warn(out,disk.name()+": thiếu hoặc chưa hỗ trợ định dạng Giao tiếp (SATA/NVMe).");}
            if(form.equals("M.2")) {
                m2+=qty;
                if(main!=null) {
                    supports(out,main,"Giao tiếp M.2 hỗ trợ",spec(disk,"Giao tiếp"),"Giao tiếp ổ M.2 / Mainboard");
                    supports(out,main,"Kích thước M.2 hỗ trợ",spec(disk,"Kích thước M.2"),"Chiều dài ổ M.2 / Mainboard");
                }
            } else if(form.equals("2.5"))bay25+=qty;
            else if(form.equals("3.5"))bay35+=qty;
            else {warn(out,disk.name()+": thiếu Form factor ổ cứng (M.2 / 2.5 / 3.5).");}
            if(protocol.equals("NVME")&&!form.equals("M.2"))warn(out,"Ổ NVMe không phải M.2: cần kiểm tra kết nối riêng; chưa xác minh tự động.");
        }
        if(main!=null) {
            if(sata>0)limit(out,(double)sata,number(main,"Số cổng SATA khả dụng",""),"Số ổ SATA vượt số cổng SATA khả dụng.","Số cổng SATA (SSD + HDD)");
            if(m2>0)limit(out,(double)m2,number(main,"Số khe M.2 khả dụng",""),"Số ổ M.2 vượt số khe khả dụng.","Số khe M.2");
            if(sata>0&&m2>0)warn(out,"Đang dùng SATA và M.2: đối chiếu sơ đồ chia sẻ lane/cổng của đúng Mainboard.");
        }
        if(box!=null) {
            if(bay25>0)limit(out,(double)bay25,number(box,"Khay 2.5 khả dụng",""),"Không đủ khay 2.5 inch trong Case.","Khay ổ cứng 2.5 inch");
            if(bay35>0)limit(out,(double)bay35,number(box,"Khay 3.5 khả dụng",""),"Không đủ khay 3.5 inch trong Case.","Khay ổ cứng 3.5 inch");
        }
    }
    private static Component p(Map<Integer,Line> by,int cat){return by.containsKey(cat)?by.get(cat).product():null;}
    private static String spec(Component c,String key){if(c==null)return null;String v=c.specs().get(key);return v==null||v.isBlank()?null:v.trim();}
    static String norm(String s) {
        if(s==null)return "";
        String n=s.toUpperCase(Locale.ROOT).replaceAll("\\s+","");
        return switch(n){case "MICRO-ATX","MICROATX","M-ATX","MATX"->"MATX";case "MINI-ITX","MINIITX","MITX"->"ITX";case "E-ATX","EATX"->"EATX";default->n;};
    }
    private static Set<String> tokens(String value){Set<String>s=new HashSet<>();if(value!=null)for(String v:value.split("[;,|]"))s.add(norm(v));return s;}
    private static Double number(Component c,String key,String unit) {
        String s=spec(c,key);if(s==null)return null;
        Matcher m=Pattern.compile("^([0-9]+(?:\\.[0-9]+)?)\\s*(?:"+Pattern.quote(unit)+")?$",Pattern.CASE_INSENSITIVE).matcher(s);
        if(!m.matches())return null;double value=Double.parseDouble(m.group(1));return Double.isFinite(value)&&value<=100000?value:null;
    }
    private static void supports(List<Check> out,Component owner,String key,String value,String title) {
        String accepted=spec(owner,key);
        if(accepted==null || value==null || value.isBlank()){warn(out,title+": thiếu thông số để xác minh.");return;}
        if(tokens(accepted).contains(norm(value)))ok(out,title+": phù hợp theo dữ liệu đã nhập.");
        else error(out,title+": không hỗ trợ "+value+".");
    }
    private static void limit(List<Check> out,Double demand,Double capacity,String error,String title) {
        if(demand==null || capacity==null){warn(out,title+": thiếu hoặc sai định dạng thông số.");return;}
        if(demand>capacity)error(out,error);else ok(out,title+": trong giới hạn.");
    }
    private static void error(List<Check> out,String m){out.add(new Check("error",m));}
    private static void warn(List<Check> out,String m){out.add(new Check("warning",m));}
    private static void ok(List<Check> out,String m){out.add(new Check("success",m));}
}
