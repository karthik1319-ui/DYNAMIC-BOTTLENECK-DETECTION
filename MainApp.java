
import javafx.application.Application;
import javafx.application.Platform;
import javafx.stage.Stage;
import javafx.scene.Scene;
import javafx.scene.control.*;
import javafx.scene.layout.*;
import javafx.scene.chart.*;
import javafx.geometry.*;
import javafx.collections.*;
import javafx.beans.property.SimpleStringProperty;

import javax.swing.*;
import java.awt.*;
import java.awt.event.*;
import java.util.*;
import java.util.List;

// ======================================================
// MAIN APPLICATION
// ======================================================

public class MainApp extends Application {

    // ==================================================
    // MODULE 1: DATA MANAGEMENT
    // ==================================================

    static class Machine {
        String id;
        double capacity;
        boolean available;

        Machine(String id, double capacity) {
            if (id == null || id.isBlank() || capacity <= 0)
                throw new IllegalArgumentException("Invalid machine details.");

            this.id = id;
            this.capacity = capacity;
            this.available = true;
        }
    }

    static class Job {
        String id;
        double processingTime;
        int priority;
        String machineId;
        double deadline;

        Job(String id, double processingTime, int priority,
            String machineId, double deadline) {

            if (id == null || id.isBlank() ||
                processingTime <= 0 || priority < 1 ||
                priority > 5 || deadline <= 0) {
                throw new IllegalArgumentException(
                    "Invalid job details. Priority must be 1-5."
                );
            }

            this.id = id;
            this.processingTime = processingTime;
            this.priority = priority;
            this.machineId = machineId == null ? "" : machineId;
            this.deadline = deadline;
        }
    }

    static class DataManagementModule {

        Map<String, Machine> machines = new LinkedHashMap<>();
        Map<String, Job> jobs = new LinkedHashMap<>();

        void addMachine(Machine machine) {
            if (machines.containsKey(machine.id))
                throw new IllegalArgumentException("Machine ID already exists.");

            machines.put(machine.id, machine);
        }

        void addJob(Job job) {
            if (jobs.containsKey(job.id))
                throw new IllegalArgumentException("Job ID already exists.");

            if (!job.machineId.isBlank() &&
                !machines.containsKey(job.machineId)) {
                throw new IllegalArgumentException("Machine does not exist.");
            }

            jobs.put(job.id, job);
        }

        Collection<Machine> getMachines() {
            return machines.values();
        }

        Collection<Job> getJobs() {
            return jobs.values();
        }
    }

    // ==================================================
    // MODULE 2: BOTTLENECK DETECTION AND JOB ANALYSIS
    // ==================================================

    static class BottleneckDetectionModule {

        List<String> analyze(DataManagementModule data) {

            List<String> results = new ArrayList<>();

            for (Machine machine : data.getMachines()) {

                double workload = data.getJobs().stream()
                    .filter(job -> job.machineId.equals(machine.id))
                    .mapToDouble(job -> job.processingTime)
                    .sum();

                double utilization =
                    (workload / machine.capacity) * 100;

                String status;

                if (!machine.available) {
                    status = "UNAVAILABLE";
                } else if (utilization >= 90) {
                    status = "CRITICAL BOTTLENECK";
                } else if (utilization >= 70) {
                    status = "HIGH WORKLOAD";
                } else {
                    status = "NORMAL";
                }

                results.add(
                    machine.id + " | " + status +
                    " | Workload: " + workload +
                    " min | Utilization: " +
                    String.format("%.1f", utilization) + "%"
                );
            }

            if (results.isEmpty())
                results.add("No machines available for analysis.");

            return results;
        }
    }

    // ==================================================
    // MODULE 3: SCHEDULING AND OPTIMIZATION
    // ==================================================

    static class ScheduleEntry {

        String jobId;
        String machineId;
        double start;
        double finish;
        int priority;
        double deadline;

        ScheduleEntry(Job job, Machine machine,
                      double start, double finish) {

            this.jobId = job.id;
            this.machineId = machine.id;
            this.start = start;
            this.finish = finish;
            this.priority = job.priority;
            this.deadline = job.deadline;
        }
    }

    static class ScheduleResult {

        List<ScheduleEntry> entries = new ArrayList<>();
        List<String> alerts = new ArrayList<>();

        double completionTime;
        double utilization;
        int deadlinesMet;
    }

    static class SchedulingOptimizationModule {

        ScheduleResult generate(DataManagementModule data) {

            if (data.machines.isEmpty() || data.jobs.isEmpty())
                throw new IllegalStateException(
                    "Add machines and jobs before scheduling."
                );

            ScheduleResult result = new ScheduleResult();

            Map<String, Double> machineClock = new HashMap<>();
            Map<String, Double> machineLoad = new HashMap<>();

            for (Machine machine : data.getMachines()) {
                machineClock.put(machine.id, 0.0);
                machineLoad.put(machine.id, 0.0);
            }

            List<Job> jobList =
                new ArrayList<>(data.getJobs());

            // Highest priority first; shorter job first
            // when priorities are equal.
            jobList.sort(
                Comparator.comparingInt((Job j) -> j.priority)
                    .reversed()
                    .thenComparingDouble(j -> j.processingTime)
            );

            for (Job job : jobList) {

                Machine selected = null;

                if (job.machineId.isBlank()) {

                    selected = data.getMachines().stream()
                        .filter(m -> m.available)
                        .min(Comparator.comparingDouble(
                            m -> machineClock.get(m.id)
                        ))
                        .orElse(null);

                } else {
                    selected = data.machines.get(job.machineId);
                }

                if (selected == null || !selected.available) {
                    result.alerts.add(
                        job.id + ": Not scheduled - machine unavailable."
                    );
                    continue;
                }

                double start = machineClock.get(selected.id);

                double finish = start + job.processingTime;

                ScheduleEntry entry =
                    new ScheduleEntry(job, selected, start, finish);

                result.entries.add(entry);

                machineClock.put(selected.id, finish);

                machineLoad.put(
                    selected.id,
                    machineLoad.get(selected.id) + job.processingTime
                );

                if (finish > selected.capacity) {
                    result.alerts.add(
                        job.id + ": Machine capacity exceeded."
                    );
                }

                if (finish > job.deadline) {
                    result.alerts.add(
                        job.id + ": Production deadline missed."
                    );
                } else {
                    result.deadlinesMet++;
                }
            }

            result.completionTime =
                machineClock.values().stream()
                    .mapToDouble(Double::doubleValue)
                    .max().orElse(0);

            double totalCapacity =
                data.getMachines().stream()
                    .filter(m -> m.available)
                    .mapToDouble(m -> m.capacity)
                    .sum();

            double totalWorkload =
                machineLoad.values().stream()
                    .mapToDouble(Double::doubleValue)
                    .sum();

            result.utilization = totalCapacity == 0
                ? 0
                : Math.min(100,
                    totalWorkload / totalCapacity * 100);

            result.entries.sort(
                Comparator.comparingDouble(e -> e.start)
            );

            return result;
        }
    }

    // ==================================================
    // MODULE 4: WHAT-IF SIMULATION
    // ==================================================

    static class WhatIfSimulationModule {

        ScheduleResult simulateMachineFailure(
            DataManagementModule original,
            String failedMachineId) {

            DataManagementModule scenario =
                new DataManagementModule();

            for (Machine machine : original.getMachines()) {

                Machine copy =
                    new Machine(machine.id, machine.capacity);

                copy.available =
                    machine.available &&
                    !machine.id.equals(failedMachineId);

                scenario.machines.put(copy.id, copy);
            }

            for (Job job : original.getJobs()) {

                String assignedMachine =
                    job.machineId.equals(failedMachineId)
                    ? "" : job.machineId;

                Job copy = new Job(
                    job.id,
                    job.processingTime,
                    job.priority,
                    assignedMachine,
                    job.deadline
                );

                scenario.jobs.put(copy.id, copy);
            }

            return new SchedulingOptimizationModule()
                .generate(scenario);
        }
    }

    // ==================================================
    // MODULE 5: JAVAFX USER INTERFACE AND OUTPUT
    // ==================================================

    DataManagementModule data =
        new DataManagementModule();

    BottleneckDetectionModule bottleneck =
        new BottleneckDetectionModule();

    SchedulingOptimizationModule scheduler =
        new SchedulingOptimizationModule();

    WhatIfSimulationModule simulation =
        new WhatIfSimulationModule();

    TableView<ScheduleEntry> table = new TableView<>();

    TextArea report = new TextArea();

    @Override
    public void start(Stage stage) {

        // Sample production data

        data.addMachine(new Machine("M-01", 480));
        data.addMachine(new Machine("M-02", 420));
        data.addMachine(new Machine("M-03", 360));

        data.addJob(new Job("J-101", 180, 5, "M-01", 240));
        data.addJob(new Job("J-102", 220, 4, "M-01", 420));
        data.addJob(new Job("J-103", 150, 3, "M-02", 300));
        data.addJob(new Job("J-104", 200, 2, "M-03", 400));

        Label title = new Label(
            "DYNAMIC PRODUCTION BOTTLENECK DETECTION"
        );

        title.setStyle(
            "-fx-font-size:22px;" +
            "-fx-font-weight:bold;" +
            "-fx-text-fill:white;"
        );

        Label subtitle = new Label(
            "Alternative Schedule Optimization System"
        );

        subtitle.setStyle("-fx-text-fill:#e0ecff;");

        VBox header = new VBox(8, title, subtitle);

        header.setPadding(new Insets(22));

        header.setStyle(
            "-fx-background-color:linear-gradient(" +
            "to right,#172554,#2563eb,#0891b2);"
        );

        TextField machineId = field("Machine ID");
        TextField capacity = field("Capacity in minutes");

        TextField jobId = field("Job ID");
        TextField processing = field("Processing time");
        TextField priority = field("Priority (1-5)");
        TextField deadline = field("Deadline in minutes");

        ComboBox<String> assigned = new ComboBox<>();
        assigned.setPromptText("Assigned machine (optional)");

        ComboBox<String> failedMachine = new ComboBox<>();
        failedMachine.setPromptText("Select machine failure");

        Button addMachine = button("Add Machine", "#2563eb");
        Button addJob = button("Add Job", "#059669");
        Button detect = button("Detect Bottlenecks", "#0891b2");
        Button generate = button("Generate Optimized Schedule", "#d97706");
        Button whatIf = button("Run What-If Simulation", "#7c3aed");

        Button swingButton = button("Open Swing Interface", "#334155");
        Button awtButton = button("Open AWT Interface", "#334155");

        GridPane form = new GridPane();

        form.setHgap(10);
        form.setVgap(10);
        form.setPadding(new Insets(16));

        int row = 0;

        form.add(new Label("MACHINE DETAILS"), 0, row++, 2, 1);
        form.add(machineId, 0, row);
        form.add(capacity, 1, row++);

        form.add(addMachine, 0, row++);

        form.add(new Label("JOB DETAILS"), 0, row++, 2, 1);

        form.add(jobId, 0, row);
        form.add(processing, 1, row++);

        form.add(priority, 0, row);
        form.add(deadline, 1, row++);

        form.add(assigned, 0, row);
        form.add(addJob, 1, row++);

        form.add(new Label("ANALYSIS AND SIMULATION"),
            0, row++, 2, 1);

        form.add(detect, 0, row);
        form.add(generate, 1, row++);

        form.add(failedMachine, 0, row);
        form.add(whatIf, 1, row++);

        form.add(swingButton, 0, row);
        form.add(awtButton, 1, row);

        form.setStyle(
            "-fx-background-color:white;" +
            "-fx-background-radius:12;"
        );

        // Schedule table

        addColumn("Job", "job");
        addColumn("Machine", "machine");
        addColumn("Start", "start");
        addColumn("Finish", "finish");
        addColumn("Priority", "priority");
        addColumn("Deadline", "deadline");

        report.setEditable(false);
        report.setPrefRowCount(10);

        VBox results = new VBox(
            10,
            new Label("PRODUCTION SCHEDULE"),
            table,
            new Label("ANALYSIS AND PERFORMANCE REPORT"),
            report
        );

        results.setPadding(new Insets(16));

        VBox.setVgrow(table, Priority.ALWAYS);

        HBox content = new HBox(15, form, results);

        content.setPadding(new Insets(15));

        HBox.setHgrow(results, Priority.ALWAYS);

        ScrollPane scroll = new ScrollPane(content);
        scroll.setFitToWidth(true);

        BorderPane root = new BorderPane(scroll);

        root.setTop(header);

        root.setStyle("-fx-background-color:#eef3fb;");

        stage.setTitle("Production Optimization System");

        stage.setScene(new Scene(root, 1150, 760));

        stage.show();

        // Add machine

        addMachine.setOnAction(e -> {

            try {
                Machine machine = new Machine(
                    machineId.getText(),
                    Double.parseDouble(capacity.getText())
                );

                data.addMachine(machine);

                assigned.getItems().add(machine.id);
                failedMachine.getItems().add(machine.id);

                report.appendText(
                    "Machine added: " + machine.id + "\n"
                );

                machineId.clear();

            } catch (Exception ex) {
                showError(ex);
            }
        });

        // Add job

        addJob.setOnAction(e -> {

            try {
                String selected =
                    assigned.getValue() == null
                    ? "" : assigned.getValue();

                Job job = new Job(
                    jobId.getText(),
                    Double.parseDouble(processing.getText()),
                    Integer.parseInt(priority.getText()),
                    selected,
                    Double.parseDouble(deadline.getText())
                );

                data.addJob(job);

                report.appendText(
                    "Job added: " + job.id + "\n"
                );

                jobId.clear();

            } catch (Exception ex) {
                showError(ex);
            }
        });

        // Bottleneck detection

        detect.setOnAction(e -> {

            report.setText(
                "BOTTLENECK DETECTION REPORT\n\n" +
                String.join(
                    "\n",
                    bottleneck.analyze(data)
                )
            );
        });

        // Generate schedule

        generate.setOnAction(e -> {

            try {
                displayResult(
                    scheduler.generate(data),
                    "OPTIMIZED PRODUCTION SCHEDULE"
                );

            } catch (Exception ex) {
                showError(ex);
            }
        });

        // What-if simulation

        whatIf.setOnAction(e -> {

            try {
                if (failedMachine.getValue() == null)
                    throw new IllegalArgumentException(
                        "Select a machine for simulation."
                    );

                ScheduleResult result =
                    simulation.simulateMachineFailure(
                        data,
                        failedMachine.getValue()
                    );

                displayResult(
                    result,
                    "WHAT-IF MACHINE FAILURE SIMULATION"
                );

            } catch (Exception ex) {
                showError(ex);
            }
        });

        // Separate Swing interface

        swingButton.setOnAction(e ->
            SwingInterface.open(data, bottleneck, scheduler)
        );

        // Separate AWT interface

        awtButton.setOnAction(e ->
            AWTInterface.open(data, bottleneck)
        );
    }

    void addColumn(String heading, String property) {

        TableColumn<ScheduleEntry, String> column =
            new TableColumn<>(heading);

        column.setCellValueFactory(value -> {

            ScheduleEntry entry = value.getValue();

            String result = switch (property) {
                case "job" -> entry.jobId;
                case "machine" -> entry.machineId;
                case "start" -> String.format("%.1f", entry.start);
                case "finish" -> String.format("%.1f", entry.finish);
                case "priority" -> "" + entry.priority;
                default -> String.format("%.1f", entry.deadline);
            };

            return new SimpleStringProperty(result);
        });

        column.setPrefWidth(100);

        table.getColumns().add(column);
    }

    void displayResult(ScheduleResult result, String heading) {

        table.setItems(
            FXCollections.observableArrayList(result.entries)
        );

        report.setText(
            heading +
            "\n\nTotal completion time: " +
            result.completionTime + " minutes" +

            "\nMachine utilization: " +
            String.format("%.1f", result.utilization) + "%" +

            "\nJobs meeting deadlines: " +
            result.deadlinesMet +

            "\n\nALERTS:\n" +

            (result.alerts.isEmpty()
                ? "No alerts."
                : String.join("\n", result.alerts))
        );
    }

    TextField field(String prompt) {
        TextField field = new TextField();
        field.setPromptText(prompt);
        return field;
    }

    Button button(String text, String color) {

        Button button = new Button(text);

        button.setMaxWidth(Double.MAX_VALUE);

        button.setStyle(
            "-fx-background-color:" + color + ";" +
            "-fx-text-fill:white;" +
            "-fx-font-weight:bold;" +
            "-fx-padding:10 12;" +
            "-fx-background-radius:8;"
        );

        return button;
    }

    void showError(Exception ex) {

        new Alert(
            Alert.AlertType.ERROR,
            ex.getMessage()
        ).showAndWait();
    }

    // ==================================================
    // SWING INTERFACE
    // ==================================================

    static class SwingInterface {

        static void open(
            DataManagementModule data,
            BottleneckDetectionModule analysis,
            SchedulingOptimizationModule scheduler
        ) {

            SwingUtilities.invokeLater(() -> {

                JFrame frame = new JFrame(
                    "Production Optimizer - Swing Interface"
                );

                frame.setSize(800, 500);
                frame.setLocationRelativeTo(null);

                JLabel heading = new JLabel(
                    "PRODUCTION CONTROL CENTER - SWING"
                );

                heading.setOpaque(true);
                heading.setBackground(new java.awt.Color(22, 34, 68));
                heading.setForeground(java.awt.Color.WHITE);
                heading.setFont(
                    new java.awt.Font("Arial", java.awt.Font.BOLD, 20)
                );

                JTextArea output = new JTextArea();
                output.setEditable(false);

                JButton detect = new JButton("Detect Bottlenecks");
                JButton schedule = new JButton("Generate Schedule");

                JPanel buttons = new JPanel();

                buttons.add(detect);
                buttons.add(schedule);

                frame.add(heading, BorderLayout.NORTH);
                frame.add(new JScrollPane(output), BorderLayout.CENTER);
                frame.add(buttons, BorderLayout.SOUTH);

                detect.addActionListener(e -> {

                    output.setText(
                        String.join(
                            "\n",
                            analysis.analyze(data)
                        )
                    );
                });

                schedule.addActionListener(e -> {

                    try {
                        ScheduleResult result =
                            scheduler.generate(data);

                        output.setText(
                            "SCHEDULE REPORT\n\n" +
                            "Completion Time: " +
                            result.completionTime +
                            " minutes\nUtilization: " +
                            String.format("%.1f", result.utilization) +
                            "%\n\n" +
                            String.join("\n", result.alerts)
                        );

                    } catch (Exception ex) {
                        output.setText(ex.getMessage());
                    }
                });

                frame.setVisible(true);
            });
        }
    }

    // ==================================================
    // AWT INTERFACE
    // ==================================================

    static class AWTInterface {

        static void open(
            DataManagementModule data,
            BottleneckDetectionModule analysis
        ) {

            EventQueue.invokeLater(() -> {

                Frame frame = new Frame(
                    "Production Optimizer - AWT Interface"
                );

                frame.setSize(700, 450);
                frame.setLayout(new BorderLayout());

                Panel header = new Panel();

                header.setBackground(
                    new java.awt.Color(22, 34, 68)
                );

                Label title = new Label(
                    "MACHINE BOTTLENECK MONITOR - AWT"
                );

                title.setForeground(java.awt.Color.WHITE);
                title.setFont(
                    new java.awt.Font("Arial", java.awt.Font.BOLD, 18)
                );

                header.add(title);

                TextArea output = new TextArea();
                output.setEditable(false);

                Button detect = new Button(
                    "Analyze Machine Workload"
                );

                detect.addActionListener(e -> {

                    output.setText(
                        String.join(
                            "\n",
                            analysis.analyze(data)
                        )
                    );
                });

                frame.add(header, BorderLayout.NORTH);
                frame.add(output, BorderLayout.CENTER);
                frame.add(detect, BorderLayout.SOUTH);

                frame.addWindowListener(
                    new WindowAdapter() {
                        public void windowClosing(WindowEvent e) {
                            frame.dispose();
                        }
                    }
                );

                frame.setVisible(true);
            });
        }
    }

    // ==================================================
    // APPLICATION START
    // ==================================================

    public static void main(String[] args) {
        launch(args);
    }
}
