module org.example.mempool {
    requires javafx.controls;
    requires javafx.fxml;
    requires org.json;


    opens org.example.mempool to javafx.fxml;
    exports org.example.mempool;
}