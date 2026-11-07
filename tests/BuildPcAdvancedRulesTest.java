import com.example.website_maytinh.dto.BuildPcDto.*;
import com.example.website_maytinh.service.*;
import java.util.*;
import java.math.BigDecimal;
public class BuildPcAdvancedRulesTest {
 static int count;
 static Line l(int cat,int qty,String... pairs){Map<String,String> spec=new HashMap<>();for(int i=0;i<pairs.length;i+=2)spec.put(pairs[i],pairs[i+1]);Component p=new Component((long)cat,cat,"Test "+cat,"SKU-"+cat,BigDecimal.TEN,99,null,spec);return new Line(p,qty,BigDecimal.TEN.multiply(BigDecimal.valueOf(qty)));}
 static List<Check> run(Line...lines){List<Check>out=new ArrayList<>();BuildPcAdvancedRules.check(List.of(lines),out);return out;}
 static void has(String level,String text,Line...lines){var checks=run(lines);if(checks.stream().noneMatch(c->c.level().equals(level)&&c.message().contains(text)))throw new AssertionError(level+" "+text+" "+checks);count++;System.out.println("PASS "+text);}
 public static void main(String[]args){
  has("error","Số thanh RAM",l(10,2,"Số thanh mỗi bộ","2","Dung lượng mỗi bộ","32GB"),l(8,1,"Số khe RAM","2","RAM tối đa","128GB"));
  has("success","Số thanh RAM",l(10,2,"Số thanh mỗi bộ","2","Dung lượng mỗi bộ","32GB"),l(8,1,"Số khe RAM","4","RAM tối đa","128GB"));
  has("error","giới hạn Mainboard",l(10,2,"Dung lượng mỗi bộ","64GB"),l(8,1,"RAM tối đa","64GB"));
  has("error","giới hạn CPU",l(7,1,"RAM tối đa","64GB"),l(8,1),l(10,2,"Dung lượng mỗi bộ","64GB"));
  has("success","Kích thước Mainboard",l(8,1,"Form factor","Micro-ATX"),l(14,1,"Mainboard hỗ trợ","ATX; mATX; Mini-ITX"));
  has("error","Kích thước Mainboard",l(8,1,"Form factor","E-ATX"),l(14,1,"Mainboard hỗ trợ","ATX; mATX"));
  has("error","VGA dài hơn",l(9,1,"Chiều dài","340 mm"),l(14,1,"Chiều dài VGA tối đa","330mm"));
  has("success","Chiều dài VGA",l(9,1,"Chiều dài","330mm"),l(14,1,"Chiều dài VGA tối đa","330mm"));
  has("error","Tản khí cao hơn",l(15,1,"Chiều cao","165 mm"),l(14,1,"Chiều cao tản tối đa","160 mm"));
  has("error","Socket tản nhiệt",l(7,1,"Socket","AM5"),l(15,1,"Socket hỗ trợ","AM4; LGA1700"));
  has("success","Socket tản nhiệt",l(7,1,"Socket","LGA 1700"),l(15,1,"Socket hỗ trợ","AM4;LGA1700"));
  has("error","Radiator AIO",l(16,1,"Kích thước radiator","360mm"),l(14,1,"Radiator hỗ trợ","120mm;240mm"));
  has("error","khoảng hở",l(9,1,"Chiều dài","310mm"),l(16,1),l(14,1,"Chiều dài VGA khi lắp radiator","280mm"));
  has("error","Chuẩn PSU",l(13,1,"Form factor","ATX"),l(14,1,"Nguồn hỗ trợ","SFX; SFX-L"));
  has("error","khoang nguồn",l(13,1,"Chiều dài","180mm"),l(14,1,"Chiều dài nguồn tối đa","160mm"));
  has("error","thiếu đầu PCIe 8-pin",l(9,1,"Yêu cầu PCIe 8-pin","3"),l(13,1,"Số đầu PCIe 8-pin","2"));
  has("error","thiếu đầu EPS",l(8,1,"Yêu cầu EPS 8-pin","2"),l(13,1,"Số đầu EPS 8-pin","1"));
  has("error","VGA khuyến nghị",l(9,1,"Nguồn khuyến nghị","750W"),l(13,1,"Công suất","650W"));
  has("error","không có khe PCIe",l(9,1),l(8,1,"Khe PCIe x16","0"));
  has("error","Số ổ SATA",l(11,2,"Giao tiếp","SATA","Form factor","2.5"),l(12,2,"Giao tiếp","SATA","Form factor","3.5"),l(8,1,"Số cổng SATA khả dụng","3"));
  has("error","Số ổ M.2",l(11,2,"Giao tiếp","NVMe","Form factor","M.2"),l(8,1,"Số khe M.2 khả dụng","1"));
  has("error","Giao tiếp ổ M.2",l(11,1,"Giao tiếp","SATA","Form factor","M.2"),l(8,1,"Giao tiếp M.2 hỗ trợ","NVMe"));
  has("error","Chiều dài ổ M.2",l(11,1,"Giao tiếp","NVMe","Form factor","M.2","Kích thước M.2","22110"),l(8,1,"Kích thước M.2 hỗ trợ","2242;2260;2280"));
  has("error","khay 3.5",l(12,2,"Giao tiếp","SATA","Form factor","3.5"),l(14,1,"Khay 3.5 khả dụng","1"));
  has("error","không có đồ họa",l(7,1,"Đồ họa tích hợp","Không"));
  has("error","không có cổng xuất hình",l(7,1,"Đồ họa tích hợp","Có"),l(8,1,"Số cổng xuất hình","0"));
  has("warning","BIOS",l(7,1),l(8,1,"CPU hỗ trợ","SKU-7"));
  has("success","BIOS hiện tại",l(7,1),l(8,1,"CPU hỗ trợ","SKU-7","CPU sẵn sàng với BIOS hiện tại","SKU-7"));
  has("error","Danh sách CPU",l(7,1),l(8,1,"CPU hỗ trợ","SKU-999"));
  has("warning","thiếu hoặc sai định dạng",l(9,1,"Chiều dài","300-340mm"),l(14,1,"Chiều dài VGA tối đa","350mm"));
  var current=List.of(l(7,1,"Socket","LGA1700"),l(8,1,"Socket","AM5"));
  if(BuildPcRules.newErrors(current,l(8,1,"Socket","AM5").product()).stream().noneMatch(c->c.message().contains("khác Socket")))throw new AssertionError("Replacement hides old conflict");
  if(BuildPcRules.newErrors(current,l(8,1,"Socket","LGA1700").product()).stream().anyMatch(c->c.message().contains("khác Socket")))throw new AssertionError("Compatible replacement rejected");
  if(!BuildPcRules.newErrors(current,l(11,1).product()).isEmpty())throw new AssertionError("Unrelated conflict rejected SSD");
  System.out.println(count+" advanced cases + 3 candidate replacement cases passed");
 }
}
