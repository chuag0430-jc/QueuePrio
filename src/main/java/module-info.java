module com.example.queueprio {
    requires javafx.controls;
    requires javafx.fxml;


    opens com.example.queueprio to javafx.fxml;
    exports com.example.queueprio;
}