package com.example.website_maytinh.service;

import com.example.website_maytinh.dto.BuildPcDto.*;
import java.io.*;
import java.nio.charset.StandardCharsets;
import java.time.*;
import java.time.format.DateTimeFormatter;
import java.util.zip.*;

/** Real XLSX, UTF-8 XML, explicit Arial font. No shared mutable state between exports. */
public final class BuildPcExcel {
    private BuildPcExcel() {}
    public static byte[] write(Quote q) throws IOException {
        ByteArrayOutputStream bytes=new ByteArrayOutputStream();
        try(ZipOutputStream zip=new ZipOutputStream(bytes,StandardCharsets.UTF_8)) {
            put(zip,"[Content_Types].xml","<Types xmlns=\"http://schemas.openxmlformats.org/package/2006/content-types\"><Default Extension=\"rels\" ContentType=\"application/vnd.openxmlformats-package.relationships+xml\"/><Default Extension=\"xml\" ContentType=\"application/xml\"/><Override PartName=\"/xl/workbook.xml\" ContentType=\"application/vnd.openxmlformats-officedocument.spreadsheetml.sheet.main+xml\"/><Override PartName=\"/xl/styles.xml\" ContentType=\"application/vnd.openxmlformats-officedocument.spreadsheetml.styles+xml\"/><Override PartName=\"/xl/worksheets/sheet1.xml\" ContentType=\"application/vnd.openxmlformats-officedocument.spreadsheetml.worksheet+xml\"/></Types>");
            put(zip,"_rels/.rels","<Relationships xmlns=\"http://schemas.openxmlformats.org/package/2006/relationships\"><Relationship Id=\"rId1\" Type=\"http://schemas.openxmlformats.org/officeDocument/2006/relationships/officeDocument\" Target=\"xl/workbook.xml\"/></Relationships>");
            put(zip,"xl/workbook.xml","<workbook xmlns=\"http://schemas.openxmlformats.org/spreadsheetml/2006/main\" xmlns:r=\"http://schemas.openxmlformats.org/officeDocument/2006/relationships\"><sheets><sheet name=\"Báo giá PC\" sheetId=\"1\" r:id=\"rId1\"/></sheets></workbook>");
            put(zip,"xl/_rels/workbook.xml.rels","<Relationships xmlns=\"http://schemas.openxmlformats.org/package/2006/relationships\"><Relationship Id=\"rId1\" Type=\"http://schemas.openxmlformats.org/officeDocument/2006/relationships/worksheet\" Target=\"worksheets/sheet1.xml\"/><Relationship Id=\"rId2\" Type=\"http://schemas.openxmlformats.org/officeDocument/2006/relationships/styles\" Target=\"styles.xml\"/></Relationships>");
            put(zip,"xl/styles.xml",styles());
            Sheet sheet=new Sheet();
            sheet.row(2,36,"PC STORE — BÁO GIÁ CẤU HÌNH");
            sheet.row(0,28,"Ngày lập",ZonedDateTime.now(ZoneId.of("Asia/Ho_Chi_Minh")).format(DateTimeFormatter.ofPattern("dd/MM/yyyy HH:mm")));
            sheet.row(1,32,"Mã sản phẩm","Tên linh kiện","Số lượng","Đơn giá (VND)","Thành tiền (VND)");
            for(Line l:q.lines()) sheet.row(0,Math.max(48,Math.ceil(l.product().name().length()/44d)*16+14),l.product().sku(),l.product().name(),l.quantity(),l.product().price(),l.subtotal());
            sheet.row(4,34,"Tổng cộng","", "", "",q.total());
            sheet.row(5,44,"Lưu ý","Báo giá tham khảo. Chưa gồm vận chuyển; không giữ hàng hoặc giữ giá.");
            for(Check c:q.checks())sheet.row(5,Math.max(40,Math.ceil(c.message().length()/44d)*16+12),switch(c.level()){case "error"->"Xung đột";case "warning"->"Cần xác minh";case "success"->"Đã kiểm tra";default->"Thông tin";},c.message());
            put(zip,"xl/worksheets/sheet1.xml",sheet.finish());
        }
        return bytes.toByteArray();
    }
    private static final class Sheet {
        private int r=0;
        private final StringBuilder s=new StringBuilder("<worksheet xmlns=\"http://schemas.openxmlformats.org/spreadsheetml/2006/main\"><sheetViews><sheetView workbookViewId=\"0\"><pane ySplit=\"3\" topLeftCell=\"A4\" activePane=\"bottomLeft\" state=\"frozen\"/></sheetView></sheetViews><cols><col min=\"1\" max=\"1\" width=\"24\" customWidth=\"1\"/><col min=\"2\" max=\"2\" width=\"54\" customWidth=\"1\"/><col min=\"3\" max=\"3\" width=\"12\" customWidth=\"1\"/><col min=\"4\" max=\"5\" width=\"22\" customWidth=\"1\"/></cols><sheetData>");
        void row(int style,double height,Object...values){
            r++;s.append("<row r=\"").append(r).append("\" ht=\"").append(height).append("\" customHeight=\"1\">");
            for(int i=0;i<values.length;i++){
                Object v=values[i];int cellStyle=style==0&&i>=3&&v instanceof Number?3:style;
                s.append("<c r=\"").append((char)('A'+i)).append(r).append("\" s=\"").append(cellStyle).append('"');
                if(v instanceof Number)s.append("><v>").append(v).append("</v></c>");
                else s.append(" t=\"inlineStr\"><is><t xml:space=\"preserve\">").append(xml(String.valueOf(v))).append("</t></is></c>");
            }s.append("</row>");
        }
        String finish(){return s+"</sheetData><mergeCells count=\"1\"><mergeCell ref=\"A1:E1\"/></mergeCells><pageMargins left=\"0.3\" right=\"0.3\" top=\"0.5\" bottom=\"0.5\" header=\"0.2\" footer=\"0.2\"/><pageSetup orientation=\"landscape\" paperSize=\"9\"/></worksheet>";}
    }
    private static String styles(){return """
        <styleSheet xmlns="http://schemas.openxmlformats.org/spreadsheetml/2006/main">
        <numFmts count="1"><numFmt numFmtId="164" formatCode="#,##0&quot; ₫&quot;"/></numFmts>
        <fonts count="4"><font><sz val="11"/><color rgb="FF183146"/><name val="Arial"/></font><font><b/><sz val="11"/><color rgb="FFFFFFFF"/><name val="Arial"/></font><font><b/><sz val="18"/><color rgb="FF183146"/><name val="Arial"/></font><font><b/><sz val="12"/><color rgb="FFDC561D"/><name val="Arial"/></font></fonts>
        <fills count="4"><fill><patternFill patternType="none"/></fill><fill><patternFill patternType="gray125"/></fill><fill><patternFill patternType="solid"><fgColor rgb="FF183146"/><bgColor indexed="64"/></patternFill></fill><fill><patternFill patternType="solid"><fgColor rgb="FFF0F5FA"/><bgColor indexed="64"/></patternFill></fill></fills>
        <borders count="2"><border/><border><left style="thin"><color rgb="FFDDE5EE"/></left><right style="thin"><color rgb="FFDDE5EE"/></right><top style="thin"><color rgb="FFDDE5EE"/></top><bottom style="thin"><color rgb="FFDDE5EE"/></bottom></border></borders>
        <cellStyleXfs count="1"><xf numFmtId="0" fontId="0" fillId="0" borderId="0"/></cellStyleXfs>
        <cellXfs count="6">
        <xf numFmtId="0" fontId="0" fillId="0" borderId="1" xfId="0" applyAlignment="1"><alignment vertical="center" wrapText="1"/></xf>
        <xf numFmtId="0" fontId="1" fillId="2" borderId="1" xfId="0" applyFont="1" applyFill="1" applyAlignment="1"><alignment vertical="center" wrapText="1"/></xf>
        <xf numFmtId="0" fontId="2" fillId="0" borderId="0" xfId="0" applyFont="1" applyAlignment="1"><alignment vertical="center"/></xf>
        <xf numFmtId="164" fontId="0" fillId="0" borderId="1" xfId="0" applyNumberFormat="1" applyAlignment="1"><alignment vertical="center" horizontal="right"/></xf>
        <xf numFmtId="164" fontId="3" fillId="3" borderId="1" xfId="0" applyFont="1" applyFill="1" applyNumberFormat="1" applyAlignment="1"><alignment vertical="center"/></xf>
        <xf numFmtId="0" fontId="0" fillId="3" borderId="1" xfId="0" applyFill="1" applyAlignment="1"><alignment vertical="center" wrapText="1"/></xf>
        </cellXfs><cellStyles count="1"><cellStyle name="Normal" xfId="0" builtinId="0"/></cellStyles></styleSheet>
        """;}
    private static String xml(String s){return s.replaceAll("[\\x00-\\x08\\x0B\\x0C\\x0E-\\x1F]","").replace("&","&amp;").replace("<","&lt;").replace(">","&gt;");}
    private static void put(ZipOutputStream z,String name,String content)throws IOException{z.putNextEntry(new ZipEntry(name));z.write(("<?xml version=\"1.0\" encoding=\"UTF-8\"?>"+content).getBytes(StandardCharsets.UTF_8));z.closeEntry();}
}
