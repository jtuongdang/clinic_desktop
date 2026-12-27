package vn.clinicmanagement.desktop.modules.system.dichvu;


import javax.swing.table.AbstractTableModel;
import java.text.Normalizer;
import java.util.*;

/** Flattened, expandable service hierarchy for a native Swing table. */
public final class DichVuDanhMucMoHinh extends AbstractTableModel {
    public enum Kind { CATEGORY, GROUP, ITEM }
    public record Row(String key,String title,int depth,Kind kind,DichVuHang item,String category,String group) {}
    private final List<DichVuHang> cacBanGhiThanhVien=new ArrayList<>();
    private final List<Row> cacDongThanhVien=new ArrayList<>();
    private final Set<String> daThuGon=new HashSet<>();
    private String tuKhoaThanhVien="",danhMucThanhVien="",nhomThanhVien="";
    // Xử lý thay thế
    public void replace(List<DichVuHang> values){cacBanGhiThanhVien.clear();cacBanGhiThanhVien.addAll(values);rebuild();}
    // Xử lý entries
    public List<DichVuHang> entries(){return List.copyOf(cacBanGhiThanhVien);}
    // Xử lý dòng
    public Row row(int index){return cacDongThanhVien.get(index);}
    // Lọc
    public void filter(String keyword,String category,String group){this.tuKhoaThanhVien=normalize(keyword);this.danhMucThanhVien=category;this.nhomThanhVien=group;rebuild();}
    // Xử lý mở rộng
    public boolean expanded(Row row){return !tuKhoaThanhVien.isEmpty()||!daThuGon.contains(row.key());}
    // Bật tắt
    public void toggle(int index){Row dong=cacDongThanhVien.get(index);if(dong.kind()==Kind.ITEM)return;if(!daThuGon.add(dong.key()))daThuGon.remove(dong.key());rebuild();}
    // Xử lý mở rộng tất cả
    public void expandAll(){daThuGon.clear();rebuild();}
    // Xử lý move
    public boolean move(String key,int direction){
        if(direction!=1&&direction!=-1)return false;
        Row daChon=cacDongThanhVien.stream().filter(r->r.key().equals(key)).findFirst().orElse(null);
        if(daChon==null)return false;
        if(daChon.kind()==Kind.ITEM){
            List<DichVuHang> cacPhanTuCungCap=cacBanGhiThanhVien.stream().filter(e->e.category().equals(daChon.category())&&e.group().equals(daChon.group())).toList();
            int hienTai=-1;for(int i=0;i<cacPhanTuCungCap.size();i++)if(cacPhanTuCungCap.get(i).key().equals(key))hienTai=i;
            int dich=hienTai+direction;
            if(dich>=0&&dich<cacPhanTuCungCap.size()){
                Collections.swap(cacBanGhiThanhVien,cacBanGhiThanhVien.indexOf(cacPhanTuCungCap.get(hienTai)),cacBanGhiThanhVien.indexOf(cacPhanTuCungCap.get(dich)));rebuild();return true;
            }
            if(cacPhanTuCungCap.size()>1)return false;
        }
        boolean cacDanhMuc=daChon.kind()==Kind.CATEGORY;
        List<String> chiDinh=new ArrayList<>(cacBanGhiThanhVien.stream().filter(e->cacDanhMuc||e.category().equals(daChon.category()))
                .map(e->cacDanhMuc?e.category():e.group()).distinct().toList());
        int hienTai=chiDinh.indexOf(cacDanhMuc?daChon.category():daChon.group()),dich=hienTai+direction;
        if(hienTai<0||dich<0||dich>=chiDinh.size())return false;
        Collections.swap(chiDinh,hienTai,dich);
        List<DichVuHang> reordered=new ArrayList<>();
        List<String> danhMucChiDinh=cacDanhMuc?chiDinh:cacBanGhiThanhVien.stream().map(DichVuHang::category).distinct().toList();
        for(String cat:danhMucChiDinh){
            List<String> nhomChiDinh=!cacDanhMuc&&cat.equals(daChon.category())?chiDinh:cacBanGhiThanhVien.stream().filter(e->e.category().equals(cat)).map(DichVuHang::group).distinct().toList();
            for(String nhom:nhomChiDinh)cacBanGhiThanhVien.stream().filter(e->e.category().equals(cat)&&e.group().equals(nhom)).forEach(reordered::add);
        }
        cacBanGhiThanhVien.clear();cacBanGhiThanhVien.addAll(reordered);rebuild();return true;
    }
    // Thêm dữ liệu giao diện
    public void add(DichVuHang entry){cacBanGhiThanhVien.add(entry);rebuild();}
    // Xử lý vị trí của
    public int indexOf(String key){for(int i=0;i<cacDongThanhVien.size();i++)if(cacDongThanhVien.get(i).key().equals(key))return i;return -1;}
    // Dựng lại
    private void rebuild(){
        cacDongThanhVien.clear();Map<String,Map<String,List<DichVuHang>>> daNhom=new LinkedHashMap<>();
        for(var e:cacBanGhiThanhVien){
            if(!danhMucThanhVien.isEmpty()&&!e.category().equals(danhMucThanhVien))continue;
            if(!nhomThanhVien.isEmpty()&&!e.group().equals(nhomThanhVien))continue;
            if(!normalize(e.category()+" "+e.group()+" "+e.name()+" "+e.code()+" "+e.equivalent()).contains(tuKhoaThanhVien))continue;
            daNhom.computeIfAbsent(e.category(),ignored->new LinkedHashMap<>()).computeIfAbsent(e.group(),ignored->new ArrayList<>()).add(e);
        }
        daNhom.forEach((cat,groups)->{
            Row c=new Row("c:"+cat,cat,0,Kind.CATEGORY,null,cat,"");cacDongThanhVien.add(c);
            if(daThuGon.contains(c.key())&&tuKhoaThanhVien.isEmpty())return;
            groups.forEach((name,items)->{
                Row g=new Row("g:"+cat+"/"+name,name,1,Kind.GROUP,null,cat,name);cacDongThanhVien.add(g);
                if(daThuGon.contains(g.key())&&tuKhoaThanhVien.isEmpty())return;
                for(var e:items)cacDongThanhVien.add(new Row(e.key(),e.code(),2,Kind.ITEM,e,cat,name));
            });
        });fireTableDataChanged();
    }
    // Chuẩn hóa
    public static String normalize(String value){return Normalizer.normalize(value==null?"":value,Normalizer.Form.NFD).replaceAll("\\p{M}+","").replace('đ','d').replace('Đ','D').toLowerCase(Locale.ROOT).strip();}
    @Override public int getRowCount(){return cacDongThanhVien.size();}
    @Override public int getColumnCount(){return 7;}
    @Override public String getColumnName(int col){return new String[]{"Mã Dịch Vụ","Mã Tương Đương","Tên Dịch Vụ","Đơn Vị","Giá Bảo Hiểm","Giá Viện Phí","Giá Dịch Vụ"}[col];}
    @Override public Object getValueAt(int row,int col){
        var phanTu=cacDongThanhVien.get(row);if(phanTu.item()==null)return col==0?phanTu.title():"";
        DichVuHang banGhi=phanTu.item();return switch(col){case 0->banGhi.code();case 1->banGhi.equivalent();case 2->banGhi.name();case 3->banGhi.unit();case 4->banGhi.insurancePrice();case 5->banGhi.hospitalPrice();default->banGhi.servicePrice();};
    }
    @Override public boolean isCellEditable(int row,int col){return false;}
}
