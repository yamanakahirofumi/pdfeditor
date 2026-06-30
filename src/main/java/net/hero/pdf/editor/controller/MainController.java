package net.hero.pdf.editor.controller;

import javafx.beans.property.SimpleStringProperty;
import javafx.fxml.FXML;
import javafx.scene.control.*;
import javafx.stage.FileChooser;
import net.hero.pdf.editor.model.*;
import net.hero.pdf.editor.service.PdfParser;

import java.io.File;
import java.io.IOException;
import java.util.HashMap;
import java.util.Map;

public class MainController {

    @FXML
    private TreeView<String> objectTree;

    @FXML
    private TableView<PropertyRow> propertyEditor;

    @FXML
    private TextArea contentArea;

    @FXML
    private Label statusLabel;

    private final PdfParser pdfParser = new PdfParser();
    private PdfDocument currentDocument;
    private final Map<TreeItem<String>, PdfObject> itemToObject = new HashMap<>();

    public record PropertyRow(String key, String value) {}

    @FXML
    @SuppressWarnings("unchecked")
    public void initialize() {
        statusLabel.setText("Ready");

        TreeItem<String> root = new TreeItem<>("No file opened");
        objectTree.setRoot(root);

        // Selection listener
        objectTree.getSelectionModel().selectedItemProperty().addListener((observable, oldValue, newValue) -> {
            if (newValue != null) {
                updateViews(newValue);
            }
        });

        // Setup TableView columns
        TableColumn<PropertyRow, String> keyCol = (TableColumn<PropertyRow, String>) propertyEditor.getColumns().get(0);
        keyCol.setCellValueFactory(data -> new SimpleStringProperty(data.getValue().key()));

        TableColumn<PropertyRow, String> valueCol = (TableColumn<PropertyRow, String>) propertyEditor.getColumns().get(1);
        valueCol.setCellValueFactory(data -> new SimpleStringProperty(data.getValue().value()));
    }

    @FXML
    private void handleOpen() {
        FileChooser fileChooser = new FileChooser();
        fileChooser.setTitle("Open PDF File");
        fileChooser.getExtensionFilters().add(new FileChooser.ExtensionFilter("PDF Files", "*.pdf"));
        File selectedFile = fileChooser.showOpenDialog(objectTree.getScene().getWindow());

        if (selectedFile != null) {
            try {
                itemToObject.clear();
                currentDocument = pdfParser.parse(selectedFile.toPath());
                displayDocument(currentDocument);
                statusLabel.setText("Opened: " + selectedFile.getName());
            } catch (IOException e) {
                statusLabel.setText("Error: " + e.getMessage());
                e.printStackTrace();
            }
        }
    }

    private void displayDocument(PdfDocument doc) {
        TreeItem<String> root = new TreeItem<>("Document: " + doc.getFilePath().getFileName());
        root.setExpanded(true);

        // Version
        root.getChildren().add(new TreeItem<>("Version: " + doc.getVersion()));

        // Trailer
        TreeItem<String> trailerItem = new TreeItem<>("Trailer");
        itemToObject.put(trailerItem, doc.getTrailer());
        populateTreeItem(trailerItem, doc.getTrailer());
        root.getChildren().add(trailerItem);

        // Pages
        TreeItem<String> pagesItem = new TreeItem<>("Pages (" + doc.getPages().size() + ")");
        pagesItem.setExpanded(true);
        for (PdfPage page : doc.getPages()) {
            TreeItem<String> pageItem = new TreeItem<>("Page " + page.pageNumber() + " (" + page.pageReference().toString() + ")");
            itemToObject.put(pageItem, page.pageDictionary());
            populateTreeItem(pageItem, page.pageDictionary());
            pagesItem.getChildren().add(pageItem);
        }
        root.getChildren().add(pagesItem);

        // Objects
        TreeItem<String> objectsItem = new TreeItem<>("Indirect Objects");
        for (Map.Entry<Integer, PdfIndirectObject> entry : doc.getObjects().entrySet()) {
            PdfIndirectObject indirect = entry.getValue();
            TreeItem<String> objItem = new TreeItem<>(indirect.objectId() + " " + indirect.generationId() + " obj");
            itemToObject.put(objItem, indirect.object());
            populateTreeItem(objItem, indirect.object());
            objectsItem.getChildren().add(objItem);
        }
        root.getChildren().add(objectsItem);

        objectTree.setRoot(root);
    }

    private void populateTreeItem(TreeItem<String> parent, PdfObject obj) {
        if (obj instanceof PdfDictionary dict) {
            for (Map.Entry<PdfName, PdfObject> entry : dict.entries().entrySet()) {
                TreeItem<String> child = new TreeItem<>(entry.getKey().toString() + ": " + getShortString(entry.getValue()));
                itemToObject.put(child, entry.getValue());
                parent.getChildren().add(child);
                if (isExpandable(entry.getValue())) {
                    populateTreeItem(child, entry.getValue());
                }
            }
        } else if (obj instanceof PdfArray array) {
            int i = 0;
            for (PdfObject element : array.elements()) {
                TreeItem<String> child = new TreeItem<>("[" + i + "]: " + getShortString(element));
                itemToObject.put(child, element);
                parent.getChildren().add(child);
                if (isExpandable(element)) {
                    populateTreeItem(child, element);
                }
                i++;
            }
        } else if (obj instanceof PdfStream stream) {
            TreeItem<String> dictItem = new TreeItem<>("Dictionary");
            itemToObject.put(dictItem, stream.dictionary());
            populateTreeItem(dictItem, stream.dictionary());
            parent.getChildren().add(dictItem);
            
            TreeItem<String> dataItem = new TreeItem<>("stream (" + stream.data().length + " bytes)");
            parent.getChildren().add(dataItem);
        }
    }

    private void updateViews(TreeItem<String> selectedItem) {
        updatePropertyEditor(selectedItem);
        updateContentArea(selectedItem);
    }

    private void updatePropertyEditor(TreeItem<String> selectedItem) {
        propertyEditor.getItems().clear();
        PdfObject obj = itemToObject.get(selectedItem);
        if (obj == null) return;

        if (obj instanceof PdfDictionary dict) {
            for (Map.Entry<PdfName, PdfObject> entry : dict.entries().entrySet()) {
                propertyEditor.getItems().add(new PropertyRow(entry.getKey().toString(), entry.getValue().toString()));
            }
        } else if (obj instanceof PdfArray array) {
            for (int i = 0; i < array.elements().size(); i++) {
                propertyEditor.getItems().add(new PropertyRow("[" + i + "]", array.elements().get(i).toString()));
            }
        } else {
            propertyEditor.getItems().add(new PropertyRow("Value", obj.toString()));
        }
    }

    private void updateContentArea(TreeItem<String> selectedItem) {
        contentArea.clear();

        // ページが選択されている場合、そのコンテンツを表示
        PdfPage page = findSelectedPage(selectedItem);
        if (page != null) {
            displayPageContent(page);
            return;
        }

        // ストリームオブジェクトが直接選択されている場合
        PdfObject obj = itemToObject.get(selectedItem);
        if (obj instanceof PdfStream stream) {
            byte[] decompressed = stream.getDecompressedData();
            contentArea.setText(new String(decompressed, java.nio.charset.StandardCharsets.UTF_8));
        }
    }

    private PdfPage findSelectedPage(TreeItem<String> selectedItem) {
        if (currentDocument == null) return null;
        String text = selectedItem.getValue();
        if (text.startsWith("Page ")) {
            for (PdfPage page : currentDocument.getPages()) {
                if (text.contains("Page " + page.pageNumber() + " ")) {
                    return page;
                }
            }
        }
        return null;
    }

    private void displayPageContent(PdfPage page) {
        PdfObject contents = page.pageDictionary().get("Contents");
        if (contents == null) {
            contentArea.setText("(No content)");
            return;
        }

        StringBuilder sb = new StringBuilder();
        if (contents instanceof PdfIndirectReference ref) {
            appendStreamContent(sb, ref);
        } else if (contents instanceof PdfArray array) {
            for (PdfObject element : array.elements()) {
                if (element instanceof PdfIndirectReference ref) {
                    appendStreamContent(sb, ref);
                    sb.append("\n");
                }
            }
        }
        contentArea.setText(sb.toString());
    }

    private void appendStreamContent(StringBuilder sb, PdfIndirectReference ref) {
        PdfIndirectObject indirect = currentDocument.getObject(ref.objectId());
        if (indirect != null && indirect.object() instanceof PdfStream stream) {
            byte[] decompressed = stream.getDecompressedData();
            sb.append(new String(decompressed, java.nio.charset.StandardCharsets.UTF_8));
        }
    }

    private String getShortString(PdfObject obj) {
        if (obj instanceof PdfDictionary) return "<<...>>";
        if (obj instanceof PdfArray) return "[...]";
        if (obj instanceof PdfStream) return "stream";
        return obj.toString();
    }

    private boolean isExpandable(PdfObject obj) {
        return obj instanceof PdfDictionary || obj instanceof PdfArray || obj instanceof PdfStream;
    }

    @FXML
    private void handleSave() {
        // TODO: 保存処理
    }

    @FXML
    private void handleExit() {
        System.exit(0);
    }
}
