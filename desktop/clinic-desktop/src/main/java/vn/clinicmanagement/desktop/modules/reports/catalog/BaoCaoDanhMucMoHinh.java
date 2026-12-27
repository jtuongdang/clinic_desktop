package vn.clinicmanagement.desktop.modules.reports.catalog;

import vn.clinicmanagement.application.reports.print.BaoCaoMau;

import javax.swing.table.AbstractTableModel;
import java.text.Normalizer;
import java.util.*;

/** Flattened, expandable category/group/template tree for a native Swing table. */
public final class BaoCaoDanhMucMoHinh extends AbstractTableModel {
    public enum Kind { CATEGORY, GROUP, REPORT }
    public record Row(String key,String title,int depth,Kind kind,BaoCaoMau report,String category,String group) {}
    private final List<BaoCaoMau> cacBanGhiThanhVien=new ArrayList<>();
    private final List<Row> cacDongThanhVien=new ArrayList<>();
    private final Set<String> daThuGon=new HashSet<>();
    private String tuKhoaThanhVien="",danhMucThanhVien="",nhomThanhVien="";
    // Xử lý thay thế
    public void replace(List<BaoCaoMau> values){cacBanGhiThanhVien.clear();cacBanGhiThanhVien.addAll(values);rebuild();}
    // Xử lý entries
    public List<BaoCaoMau> entries(){return List.copyOf(cacBanGhiThanhVien);}
    // Xử lý dòng
    public Row row(int index){return cacDongThanhVien.get(index);}
    // Lọc
    public void filter(String keyword,String category,String group){this.tuKhoaThanhVien=normalize(keyword);this.danhMucThanhVien=category;this.nhomThanhVien=group;rebuild();}
    // Xử lý mở rộng
    public boolean expanded(Row row){return !tuKhoaThanhVien.isEmpty()||!daThuGon.contains(row.key());}
    // Bật tắt
    public void toggle(int index){Row dong=cacDongThanhVien.get(index);if(dong.kind()==Kind.REPORT)return;if(!daThuGon.add(dong.key()))daThuGon.remove(dong.key());rebuild();}
    // Xử lý mở rộng tất cả
    public void expandAll(){daThuGon.clear();rebuild();}
    // Xử lý move
    public boolean move(String key,int direction){
        if(direction!=1&&direction!=-1)return false;
        Row daChon=cacDongThanhVien.stream().filter(r->r.key().equals(key)).findFirst().orElse(null);
        if(daChon==null)return false;
        if(daChon.kind()==Kind.REPORT){
            List<BaoCaoMau> cacPhanTuCungCap=cacBanGhiThanhVien.stream().filter(e->e.phanLoai().equals(daChon.category())&&e.nhom().equals(daChon.group())).toList();
            int hienTai=-1;for(int i=0;i<cacPhanTuCungCap.size();i++)if(cacPhanTuCungCap.get(i).maDinhDanh().equals(key))hienTai=i;
            int dich=hienTai+direction;
            if(dich>=0&&dich<cacPhanTuCungCap.size()){
                Collections.swap(cacBanGhiThanhVien,cacBanGhiThanhVien.indexOf(cacPhanTuCungCap.get(hienTai)),cacBanGhiThanhVien.indexOf(cacPhanTuCungCap.get(dich)));rebuild();return true;
            }
            if(cacPhanTuCungCap.size()>1)return false;
        }
        boolean cacDanhMuc=daChon.kind()==Kind.CATEGORY;
        List<String> chiDinh=new ArrayList<>(cacBanGhiThanhVien.stream().filter(e->cacDanhMuc||e.phanLoai().equals(daChon.category()))
                .map(e->cacDanhMuc?e.phanLoai():e.nhom()).distinct().toList());
        int hienTai=chiDinh.indexOf(cacDanhMuc?daChon.category():daChon.group()),dich=hienTai+direction;
        if(hienTai<0||dich<0||dich>=chiDinh.size())return false;
        Collections.swap(chiDinh,hienTai,dich);
        List<BaoCaoMau> reordered=new ArrayList<>();
        List<String> danhMucChiDinh=cacDanhMuc?chiDinh:cacBanGhiThanhVien.stream().map(BaoCaoMau::phanLoai).distinct().toList();
        for(String cat:danhMucChiDinh){
            List<String> nhomChiDinh=!cacDanhMuc&&cat.equals(daChon.category())?chiDinh:cacBanGhiThanhVien.stream().filter(e->e.phanLoai().equals(cat)).map(BaoCaoMau::nhom).distinct().toList();
            for(String nhom:nhomChiDinh)cacBanGhiThanhVien.stream().filter(e->e.phanLoai().equals(cat)&&e.nhom().equals(nhom)).forEach(reordered::add);
        }
        cacBanGhiThanhVien.clear();cacBanGhiThanhVien.addAll(reordered);rebuild();return true;
    }
    // Thêm dữ liệu giao diện
    public void add(BaoCaoMau entry){cacBanGhiThanhVien.add(entry);rebuild();}
    // Gắn
    public void attach(String key,String path,String file){
        for(int i=0;i<cacBanGhiThanhVien.size();i++)if(cacBanGhiThanhVien.get(i).maDinhDanh().equals(key)){
            var e=cacBanGhiThanhVien.get(i);cacBanGhiThanhVien.set(i,new BaoCaoMau(e.maDinhDanh(),e.phanLoai(),e.nhom(),e.ten(),file,e.maBaoCao(),path));break;
        }rebuild();
    }
    // Xử lý vị trí của
    public int indexOf(String key){for(int i=0;i<cacDongThanhVien.size();i++)if(cacDongThanhVien.get(i).key().equals(key))return i;return -1;}
    // Dựng lại
    private void rebuild(){
        cacDongThanhVien.clear();Map<String,Map<String,List<BaoCaoMau>>> daNhom=new LinkedHashMap<>();
        for(var e:cacBanGhiThanhVien){
            if(!danhMucThanhVien.isEmpty()&&!e.phanLoai().equals(danhMucThanhVien))continue;
            if(!nhomThanhVien.isEmpty()&&!e.nhom().equals(nhomThanhVien))continue;
            if(!normalize(e.phanLoai()+" "+e.nhom()+" "+e.ten()+" "+e.tenTep()+" "+e.maBaoCao()).contains(tuKhoaThanhVien))continue;
            daNhom.computeIfAbsent(e.phanLoai(),ignored->new LinkedHashMap<>()).computeIfAbsent(e.nhom(),ignored->new ArrayList<>()).add(e);
        }
        daNhom.forEach((cat,groups)->{
            Row c=new Row("c:"+cat,cat,0,Kind.CATEGORY,null,cat,"");cacDongThanhVien.add(c);
            if(daThuGon.contains(c.key())&&tuKhoaThanhVien.isEmpty())return;
            groups.forEach((name,items)->{
                Row g=new Row("g:"+cat+"/"+name,name,1,Kind.GROUP,null,cat,name);cacDongThanhVien.add(g);
                if(daThuGon.contains(g.key())&&tuKhoaThanhVien.isEmpty())return;
                for(var e:items)cacDongThanhVien.add(new Row(e.maDinhDanh(),e.ten(),2,Kind.REPORT,e,cat,name));
            });
        });fireTableDataChanged();
    }
    // Chuẩn hóa
    public static String normalize(String value){return Normalizer.normalize(value==null?"":value,Normalizer.Form.NFD).replaceAll("\\p{M}+","").replace('đ','d').replace('Đ','D').toLowerCase(Locale.ROOT).strip();}
    @Override public int getRowCount(){return cacDongThanhVien.size();}
    @Override public int getColumnCount(){return 3;}
    @Override public String getColumnName(int col){return new String[]{"Tên Báo Cáo","Tên Tập Tin","ID"}[col];}
    @Override public Object getValueAt(int row,int col){var phanTu=cacDongThanhVien.get(row);return switch(col){case 0->phanTu.title();case 1->phanTu.report()==null?"":phanTu.report().tenTep();default->phanTu.report()==null?"":phanTu.report().maBaoCao();};}
    @Override public boolean isCellEditable(int row,int col){return false;}
}
