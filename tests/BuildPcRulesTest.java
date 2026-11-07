import com.example.website_maytinh.dto.BuildPcDto.*;
import com.example.website_maytinh.service.*;
import java.util.*;
import java.math.BigDecimal;
import java.nio.file.*;
public class BuildPcRulesTest {
 static Line line(int cat,int stock,int qty,Map<String,String> specs){Component p=new Component((long)cat,cat,"Linh kiện <test>","SKU-"+cat,new BigDecimal("100000"),stock,null,specs);return new Line(p,qty,p.price().multiply(BigDecimal.valueOf(qty)));}
 static void check(boolean b,String name){if(!b)throw new AssertionError(name);System.out.println("PASS "+name);}
 public static void main(String[] args)throws Exception{
  Line cpu=line(7,2,1,Map.of("Socket","LGA 1700","TDP","125W")),main=line(8,2,1,Map.of("Socket","lga1700","Chuẩn RAM","DDR4"));
  var q=BuildPcRules.evaluate(List.of(cpu,main));check(!q.hasErrors(),"Normalized sockets");
  check(BuildPcRules.evaluate(List.of(cpu,line(8,2,1,Map.of("Socket","AM5")))).hasErrors(),"Wrong socket in either selection order");
  check(BuildPcRules.evaluate(List.of(main,line(10,2,1,Map.of("Chuẩn RAM","DDR5")))).hasErrors(),"Wrong RAM");
  check(BuildPcRules.evaluate(List.of(line(10,1,2,Map.of()))).hasErrors(),"Stock shortage");
  check(BuildPcRules.evaluate(List.of(line(10,2,2,Map.of()))).total().equals(new BigDecimal("200000")),"Quantity total");
  q=BuildPcRules.evaluate(List.of(cpu,line(9,2,1,Map.of("TDP","300 W")),line(13,2,1,Map.of("Công suất","500W"))));
  check(q.hasErrors()&&q.recommendedWatts()==700,"Insufficient PSU");
  check(BuildPcRules.evaluate(List.of(line(7,2,1,Map.of()))).recommendedWatts()==null,"Missing TDP is unknown");
  check(BuildPcRules.evaluate(List.of(line(15,2,1,Map.of()),line(16,2,1,Map.of()))).hasErrors(),"Two CPU coolers");
  check(BuildPcRules.evaluate(List.of()).total().equals(BigDecimal.ZERO),"Empty configuration");
  var noGpuTdp=BuildPcRules.evaluate(List.of(cpu,line(9,2,1,Map.of())));
  check(noGpuTdp.recommendedWatts()==null && noGpuTdp.checks().stream().anyMatch(c->c.level().equals("warning")&&c.message().contains("Thiếu TDP")),"Selected VGA without TDP warns instead of crashing");
  check(BuildPcRules.evaluate(List.of(line(7,2,1,Map.of()),line(9,2,1,Map.of()))).recommendedWatts()==null,"CPU and VGA both missing TDP");
  check(BuildPcRules.evaluate(List.of(cpu,line(9,2,1,Map.of("TDP","unknown")))).recommendedWatts()==null,"Invalid VGA TDP warns instead of crashing");
  check(BuildPcRules.newErrors(List.of(cpu),line(9,2,1,Map.of()).product()).isEmpty(),"Candidate VGA without TDP can be listed");
  check(BuildPcExcel.write(noGpuTdp).length>0,"Excel export tolerates unknown VGA TDP");
  Files.write(Path.of(args.length>0?args[0]:"/tmp/test-quote.xlsx"),BuildPcExcel.write(q));
 }
}
