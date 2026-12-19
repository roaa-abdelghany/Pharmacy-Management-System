package com.pharmacy.controller;

import com.pharmacy.enums.PaymentMethod;
import com.pharmacy.exception.PaymentException;
import com.pharmacy.service.PaymentService;
import com.pharmacy.service.SalesService;
import com.pharmacy.model.Sale;
import com.pharmacy.enums.SaleStatus;
import javafx.fxml.FXML;
import javafx.scene.control.*;

import java.math.BigDecimal;

public class PaymentController {
    @FXML
    private TextField saleIdField;
    @FXML
    private ComboBox<String> pendingSaleCombo;
    @FXML
    private ComboBox<PaymentMethod> methodCombo;
    @FXML
    private TextField cashReceivedField;
    @FXML
    private Label changeLabel;
    @FXML
    private Label statusLabel;
    @FXML
    private Button processButton;
    private final PaymentService paymentService = new PaymentService();
    private final SalesService salesService = new SalesService();

    @FXML
    public void initialize() {
        methodCombo.getItems().setAll(PaymentMethod.values());
        methodCombo.setValue(PaymentMethod.CASH);
        methodCombo.valueProperty().addListener((obs, oldValue, newValue) -> updateCashVisibility());
        cashReceivedField.textProperty().addListener((obs, oldValue, newValue) -> changeLabel.setText("Change: calculated after payment"));
        updateCashVisibility();
        refreshPendingSales();
        pendingSaleCombo.valueProperty().addListener((obs, oldValue, newValue) -> {
            if (newValue != null && newValue.startsWith("Sale #")) {
                int separator = newValue.indexOf(" ", 6);
                saleIdField.setText(separator > 0 ? newValue.substring(6, separator) : newValue.substring(6));
            }
        });
    }

    @FXML
    private void refreshPendingSales() {
        try {
            var options = salesService.getSalesHistory().stream()
                    .filter(sale -> sale.getStatus() == SaleStatus.DRAFT || sale.getStatus() == SaleStatus.PENDING_PAYMENT)
                    .map(sale -> "Sale #" + sale.getSaleId() + " — " + sale.getTotalAmount().toPlainString() + " EGP — " + sale.getStatus())
                    .toList();
            pendingSaleCombo.getItems().setAll(options);
            if (options.isEmpty()) statusLabel.setText("No unpaid sales. Create a sale first from the Sales page.");
        } catch (Exception ex) {
            statusLabel.setText("Could not load unpaid sales: " + ex.getMessage());
        }
    }

    private void updateCashVisibility() {
        boolean cash = methodCombo.getValue() == PaymentMethod.CASH;
        cashReceivedField.setDisable(!cash);
        cashReceivedField.setPromptText(cash ? "Amount received (EGP)" : "Not required for this method");
    }

    @FXML
    private void handleProcessPayment() {
        statusLabel.setText("");
        changeLabel.setText("Change: —");
        try {
            int saleId = Integer.parseInt(saleIdField.getText().trim());
            BigDecimal received = methodCombo.getValue() == PaymentMethod.CASH
                    ? new BigDecimal(cashReceivedField.getText().trim()) : null;
            PaymentService.PaymentResult result = paymentService.processPayment(saleId, methodCombo.getValue(), received);

            if (result.payment().getPaymentStatus() == com.pharmacy.enums.PaymentStatus.SUCCESSFUL) {
                changeLabel.setText("Change: " + result.change().toPlainString() + " EGP");
                statusLabel.setStyle("-fx-text-fill: #15803d; -fx-font-weight: bold;");
                statusLabel.setText("Payment successful. Payment ID: " + result.payment().getPaymentId() + ". Sale completed, stock deducted and receipt " + result.receipt().getReceiptNumber() + " created.");
                refreshPendingSales();
            } else {
                statusLabel.setStyle("-fx-text-fill: #b45309; -fx-font-weight: bold;");
                statusLabel.setText("Payment status: " + result.payment().getPaymentStatus() + ". Sale was not completed.");
            }
        } catch (NumberFormatException ex) {
            showError("Enter a valid sale ID and cash amount.");
        } catch (PaymentException | IllegalArgumentException ex) {
            showError(ex.getMessage());
        }
    }

    private void showError(String message) {
        statusLabel.setStyle("-fx-text-fill: #b91c1c; -fx-font-weight: bold;");
        statusLabel.setText(message == null ? "Payment failed." : message);
    }
}
