import com.example.website_maytinh.dto.BuildPcDto.*;
import com.example.website_maytinh.service.*;
import java.util.*;import java.math.BigDecimal;import java.io.*;import java.util.zip.*;import java.nio.charset.StandardCharsets;
public class BuildPcAccessoriesTest {
 static void check(boolean v,String name){if(!v)throw new AssertionError(name);}
 static Line item(int cat,int qty,int stock){var c=new Component((long)cat,cat,"Product "+cat,"SKU-"+cat,new BigDecimal("100"),stock,null,Map.of("Socket","WRONG","TDP","9999W","Công suất","1W"));return new Line(c,qty,c.price().multiply(BigDecimal.valueOf(qty)));}
 public static void main(String[]args)throws Exception {
  check(BuildPcCatalogPolicy.MAX_GROUPS==19,"19 groups");
  check(!BuildPcCatalogPolicy.selectable(4)&&!BuildPcCatalogPolicy.selectable(26)&&!BuildPcCatalogPolicy.selectable(null),"Reject prebuilt/unknown");
  for(int c=7;c<=25;c++){check(BuildPcCatalogPolicy.selectable(c),"Selectable "+c);check(BuildPcCatalogPolicy.core(c)==(c<=16),"Core boundary");}
  var base=List.of(item(7,1,20),item(8,1,20));var before=BuildPcRules.evaluate(base);var with=new ArrayList<>(base);
  for(int c=17;c<=25;c++){check(BuildPcCatalogPolicy.multiple(c),"Accessory qty");with.add(item(c,2,20));check(BuildPcRules.newErrors(base,item(c,1,20).product()).isEmpty(),"No accessory compatibility");}
  var after=BuildPcRules.evaluate(with);check(after.checks().equals(before.checks()),"Accessory specs must not affect checks");check(Objects.equals(before.recommendedWatts(),after.recommendedWatts()),"No accessory power calculation");check(after.total().equals(new BigDecimal("2000")),"All accessories included in total");check(after.lines().size()==11,"Not capped at 10 lines");
  check(BuildPcRules.evaluate(List.of(item(18,3,2))).hasErrors(),"Stock still enforced");
  var all=new ArrayList<Line>();for(int c=7;c<=25;c++)all.add(item(c,1,20));check(BuildPcRules.evaluate(all).lines().size()==19,"All groups retained");
  String xml="";try(var zip=new ZipInputStream(new ByteArrayInputStream(BuildPcExcel.write(after)),StandardCharsets.UTF_8)){ZipEntry e;while((e=zip.getNextEntry())!=null)if(e.getName().equals("xl/worksheets/sheet1.xml"))xml=new String(zip.readAllBytes(),StandardCharsets.UTF_8);}
  for(int c=17;c<=25;c++)check(xml.contains("Product "+c),"Accessory in Excel "+c);check(xml.contains("2000"),"Excel total");
  System.out.println("PASS: 19 groups, optional quantities, unchanged core checks/power, stock validation, all accessories exported to Excel.");
 }
}
