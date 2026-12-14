module com.mycompany.scaperuntlp {
    requires javafx.controls;
    requires javafx.graphics;
    requires javafx.base;
    requires javafx.fxml;
    requires java.sql;
    requires java.desktop;
    requires org.postgresql.jdbc;

    exports com.mycompany.scaperuntlp;
    exports com.mycompany.scaperuntlp.view to javafx.fxml;
    opens com.mycompany.scaperuntlp.controller to javafx.fxml;
}
