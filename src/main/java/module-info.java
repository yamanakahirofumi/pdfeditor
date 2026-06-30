module net.hero.pdf.editor {
    requires javafx.controls;
    requires javafx.fxml;

    opens net.hero.pdf.editor to javafx.fxml;
    opens net.hero.pdf.editor.controller to javafx.fxml;
    exports net.hero.pdf.editor;
}
