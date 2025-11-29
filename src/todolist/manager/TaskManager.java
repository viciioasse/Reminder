package todolist.manager;

import todolist.model.*;
import java.util.*;
import java.io.*;
import java.time.LocalDate;
import java.time.LocalTime;
import java.time.format.DateTimeParseException;

public class TaskManager {
    Scanner scanner = new Scanner(System.in);
    private static List<Task> TaskList = new ArrayList<>();
    private final String fileName = "HistoryTasks.txt";

    public TaskManager() {
        loadTask();
    }

    private void loadTask() {
        File file = new File(fileName);

        try {
            if(!file.exists()) {
                file.createNewFile();
                return;
            }
            
            try(BufferedReader reader = new BufferedReader(new FileReader(file))) {
                String line;
                while((line = reader.readLine()) != null) {
                    Task task = Task.fromFile(line);
                    if(task != null){
                        TaskList.add(task);
                    }
                }
            } catch(Exception e){
                System.out.println("Error loading file: " + e.getMessage());
            }

        } catch(IOException e) {
            System.out.println("Error make file " + e.getMessage());
        }
    }

    private void saveTaskToFile() {
        try(BufferedWriter writer = new BufferedWriter(new FileWriter(fileName))) {
            for(Task task : TaskList) {
                writer.write(task.toString());
                writer.newLine();
            }
        } catch(IOException e) {
            System.out.println("Error saving file: " + e.getMessage());
        }
    }

    private Task findByTitle(String title) {
        for (Task task : TaskList) {
            if(task.getTitle().equalsIgnoreCase(title.trim())) {
                return task;
            }
        }
        return null;
    }

    // Programmatic API for GUI / other callers
    public List<Task> getTasks() {
        return new ArrayList<>(TaskList);
    }

    public boolean addTask(String title, String description, LocalTime time, LocalDate date) {
        if (title == null || title.trim().isEmpty()) return false;
        if (findByTitle(title) != null) return false;
        Task task = new Task(title, time, date, description, false);
        TaskList.add(task);
        saveTaskToFile();
        return true;
    }

    // convenience overloaded method (keeps backward compatibility)
    public boolean addTask(String title, LocalTime time, LocalDate date) {
        return addTask(title, "", time, date);
    }

    public boolean deleteTaskByTitle(String title) {
        Task found = findByTitle(title);
        if (found == null) return false;
        TaskList.remove(found);
        saveTaskToFile();
        return true;
    }

    public boolean markAsFinishedByTitle(String title) {
        Task found = findByTitle(title);
        if (found == null) return false;
        if (!found.isDone()) {
            found.markAsDone();
            saveTaskToFile();
        }
        return true;
    }

    public boolean unmarkAsFinishedByTitle(String title) {
        Task found = findByTitle(title);
        if (found == null) return false;
        if (found.isDone()) {
            found.setDone(false);
            saveTaskToFile();
        }
        return true;
    }

    public boolean editTaskTime(String title, LocalTime newTime) {
        Task found = findByTitle(title);
        if (found == null) return false;
        found.setTime(newTime);
        saveTaskToFile();
        return true;
    }

    public boolean editTaskTitle(String oldTitle, String newTitle) {
        if (newTitle == null || newTitle.trim().isEmpty()) return false;
        Task found = findByTitle(oldTitle);
        if (found == null) return false;
        if (!oldTitle.equalsIgnoreCase(newTitle) && findByTitle(newTitle) != null) return false;
        found.setTitle(newTitle);
        saveTaskToFile();
        return true;
    }

    public boolean editTaskDescription(String title, String description) {
        Task found = findByTitle(title);
        if (found == null) return false;
        found.setDescription(description);
        saveTaskToFile();
        return true;
    }

    public boolean editTaskDate(String title, LocalDate newDate) {
        Task found = findByTitle(title);
        if (found == null) return false;
        found.setDate(newDate);
        saveTaskToFile();
        return true;
    }

    public void addTask() {
        try {
            System.out.print("Title: ");
            String title = scanner.nextLine();
            if (findByTitle(title) != null) {
                System.out.println("Task with title '" + title + "' already exists.");
                return;
            }
            System.out.print("Description: ");
            String description = scanner.nextLine();
            System.out.print("Time (HH:MM): ");
            LocalTime time = LocalTime.parse(scanner.nextLine());
            System.out.print("Date (YYYY-MM-DD): ");
            LocalDate date = LocalDate.parse(scanner.nextLine());
    
            Task task = new Task(title, time, date, description, false);
            TaskList.add(task);
            saveTaskToFile();
            System.out.println("Task Successfully Added!");
        } catch (DateTimeParseException e) {
            System.err.println("Error: Invalid date/time format. Please use HH:MM and YY-MM-DD!");
        } catch(Exception e) {
            System.out.println("Error: " + e.getMessage());
        }
    }

    public void showTaks() {
        System.out.println("=============================================================================================");
        System.out.printf("%-8s | %-25s | %-30s | %-12s | %-10s\n", "Done", "Title", "Description", "Date", "Time");
        System.out.println("=============================================================================================");

        if(TaskList.isEmpty()) {
            System.out.println("No Tasks Available!");
            System.out.println("==================================================================================");
            return;
        }
        for(Task task : TaskList) {
            String isDoneString = task.isDone() ? "Done" : "Pending";
            System.out.printf("%-8s | %-25s | %-30s | %-12s | %-10s\n", isDoneString, task.getTitle(), task.getDescription(), task.getDate(), task.getTime());
        }
        System.out.println("==================================================================================");
    }

    public void editTask() {
        if(TaskList.isEmpty()) {
            System.out.println("No task Available!");
            return;
        }
        try {
            System.out.print("Enter title: ");
            String title = scanner.nextLine();

            Task found = findByTitle(title);
            if(found == null) {
                System.out.println("Taks not found!");
                return;
            }

            try {
                System.out.println("1. Edit time");
                System.out.println("2. Edit date");
                System.out.print("Choose: ");
                int choice = scanner.nextInt();
                scanner.nextLine();

                switch (choice) {
                    case 1:
                        System.out.print("New Time (HH:MM): ");
                        LocalTime time = LocalTime.parse(scanner.nextLine());
                        found.setTime(time);
                        System.out.println("Task's Time Successfully Update!");
                        break;
                    case 2:
                        System.out.print("New Date (YYYY-MM-DD): ");
                        LocalDate date = LocalDate.parse(scanner.nextLine());
                        found.setDate(date);
                        System.out.println("Task's Date Successfully Updated!");
                        break;
                    default:
                        System.out.println("Invalid choice!");
                        return;
                }
                saveTaskToFile();
            } catch (Exception e) {
                System.out.println("Error input: " + e.getMessage());
                scanner.nextLine();
            }
        } catch (Exception e) {
            System.out.println("Error editing task: " + e.getMessage());
        }
    }

    public void deleteTask() {
        if(TaskList.isEmpty()) {
            System.out.println("No task Available!");
            return;
        }

        try {
            System.out.print("Enter title: ");
            String title = scanner.nextLine();

            Task found = findByTitle(title);

            if(found == null) {
                System.out.println("Task Not Found!");
                return;
            }

            TaskList.remove(found);
            saveTaskToFile();
            System.out.println("Task " + found.getTitle() + " Successfully Deleted!");
        } catch (Exception e) {
            System.err.println("Error deleting task: " + e.getMessage());
        }
    }

    public void markAsFinished() {
        if(TaskList.isEmpty()) {
            System.out.println("No task Available!");
            return;
        }

        try {
            System.out.print("Enter title: ");
            String title = scanner.nextLine();

            Task found  = findByTitle(title);

            if(found == null) {
                System.out.println("Task Not Found!");
                return;
            }

            if(found.isDone() == true) {
                System.out.println("Task " + found.getTitle() + " is already finished!");
            } else {
                found.markAsDone();
                saveTaskToFile();
                System.out.println("Task " + found.getTitle() + " marked as finished");
            }
        } catch (Exception e) {
            System.err.println("Error marking task as finished: " + e.getMessage());
        }
    }

    public void showMenu() {
        System.out.println("========== TimeTo ==========");
        System.out.println("A. Add Task");
        System.out.println("V. View Task");
        System.out.println("E. Edit Date/Time Task");
        System.out.println("D. Delete Task");
        System.out.println("F. Mark Task Finished");
        System.out.println("M. Show Menu");
        System.out.println("Q. Quit Program");
    }
}
