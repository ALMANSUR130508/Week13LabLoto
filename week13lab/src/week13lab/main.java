package week13lab;

import java.security.SecureRandom;
import java.sql.Connection;
import java.sql.DriverManager;
import java.sql.PreparedStatement;
import java.util.ArrayList;
import java.util.Collections;
import java.util.Enumeration;
import java.util.Hashtable;
import java.util.List;
import javafx.application.Application;
import javafx.application.Platform;
import javafx.geometry.Insets;
import javafx.scene.Scene;
import javafx.scene.control.Button;
import javafx.scene.control.Label;
import javafx.scene.control.TextArea;
import javafx.scene.control.TextField;
import javafx.scene.layout.GridPane;
import javafx.scene.layout.VBox;
import javafx.stage.Stage;

public class main extends Application {

    private static final String URL = "jdbc:mysql://localhost:3306/userdb";
    private static final String USER = "root";
    private static final String PASS = "class123";
    private final SecureRandom rand = new SecureRandom();

    @Override
    public void start(Stage stage) {
        TextField minField = new TextField("1");
        TextField maxField = new TextField("42");
        TextField qtyField = new TextField("6");

        Button btn = new Button("Generate Lotto Numbers");
        TextArea out = new TextArea();
        out.setEditable(false);

        GridPane grid = new GridPane();
        grid.setHgap(8);
        grid.setVgap(8);
        grid.add(new Label("Minimum number:"), 0, 0);
        grid.add(minField, 1, 0);
        grid.add(new Label("Maximum number:"), 0, 1);
        grid.add(maxField, 1, 1);
        grid.add(new Label("Quantity of balls:"), 0, 2);
        grid.add(qtyField, 1, 2);

        btn.setOnAction(e -> {
            try {
                int a = Integer.parseInt(minField.getText().trim());
                int b = Integer.parseInt(maxField.getText().trim());
                int k = Integer.parseInt(qtyField.getText().trim());

                if (a < 0 || b > 100 || a > b || k <= 0 || k > b - a + 1) {
                    out.setText("Invalid range (0-100).");
                    return;
                }
                out.clear();
                runThreads(a, b, k, out);
            } catch (NumberFormatException ex) {
                out.setText("Enter valid integers.");
            }
        });

        VBox root = new VBox(10, grid, btn, out);
        root.setPadding(new Insets(12));
        stage.setScene(new Scene(root, 400, 300));
        stage.setTitle("Lab6");
        stage.show();
    }

    private void runThreads(int min, int max, int qty, TextArea out) {
        Hashtable<String, String> table = new Hashtable<>();
        int runs = Math.min(5, qty);

        for (int i = 1; i <= runs; i++) {
            int n = i;
            Thread t = new Thread(() -> {
                String res = drawBalls(min, max, qty);
                table.put("Run" + n, res);
                saveDB(n, min, max, qty, res);
                Platform.runLater(() -> out.appendText("Run " + n + ": " + res + "\n"));
            });
            t.start();
            try { t.join(); } catch (InterruptedException ignored) {}
        }

        Enumeration<String> keys = table.keys();
        String last = "";
        while (keys.hasMoreElements()) {
            last = table.get(keys.nextElement());
        }

        String finalLast = last;
        Platform.runLater(() -> out.appendText("Your lotto numbers are:\n" + finalLast));
    }

    private String drawBalls(int min, int max, int qty) {
        List<Integer> balls = new ArrayList<>();
        while (balls.size() < qty) {
            int x = rand.nextInt(max - min + 1) + min;
            if (!balls.contains(x)) balls.add(x);
        }
        Collections.sort(balls);
        return balls.toString().replace("[", "").replace("]", "");
    }

    private void saveDB(int run, int min, int max, int qty, String nums) {
        String sql = "INSERT INTO lotto_results (run_number, min_num, max_num, balls_count, lotto_numbers) VALUES (?,?,?,?,?)";
        try (Connection c = DriverManager.getConnection(URL, USER, PASS);
             PreparedStatement ps = c.prepareStatement(sql)) {
            ps.setInt(1, run);
            ps.setInt(2, min);
            ps.setInt(3, max);
            ps.setInt(4, qty);
            ps.setString(5, nums);
            ps.executeUpdate();
        } catch (Exception ex) {
            System.out.println("DB: " + ex.getMessage());
        }
    }

    public static void main(String[] args) {
        launch(args);
    }
}