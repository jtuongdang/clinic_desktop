import java.nio.file.*;
import java.sql.*;
import java.util.*;
import vn.clinicmanagement.infrastructure.persistence.ketnoi.SqlConnection;
import vn.clinicmanagement.application.hr.security.PBKDF2BamMatKhauNhanVien;

/** Configure known test credentials only inside the newly restored, disposable QA clone. */
class PrepareModuleQa {
    public static void main(String[] args) throws Exception {
        String database=System.getenv("CLINIC_QA_DATABASE"),password=System.getenv("CLINIC_QA_PASSWORD");
        if(database==null || !database.matches("clinic_qa_cls_modules_[0-9_]+") || password==null || password.length()<16)
            throw new IllegalArgumentException("A dedicated module QA database and test password are required");
        Properties p=new Properties();try(var in=Files.newInputStream(Path.of(args[0]))) {p.load(in);}
        String url=p.getProperty("db.url").replaceAll("(?i)databaseName=[^;]+","databaseName="+database);
        SqlConnection.configure(url,p.getProperty("db.username"),p.getProperty("db.password"));
        String hash=new PBKDF2BamMatKhauNhanVien().bamMatKhauNhanVien(password.toCharArray());
        try(var c=SqlConnection.getConnection()) {
            if(!database.equals(c.getCatalog()))throw new IllegalStateException("QA database mismatch");
            try(var q=c.prepareStatement("UPDATE NhanVien SET passwordHash=?,loginFailureWindowStartedAt=NULL,loginFailureCount=0,loginLastFailureAt=NULL,loginDelaySeconds=0,loginNextAllowedAt=NULL WHERE isDeleted=0")) {
                q.setString(1,hash);System.out.println("QA-only credentials configured for "+q.executeUpdate()+" existing test users");
            }
        }
    }
}
