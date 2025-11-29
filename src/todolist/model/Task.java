package todolist.model;

import java.time.LocalDate;
import java.time.LocalTime;
import java.time.format.DateTimeParseException;

public class Task {
    //variable
    private String title;
    private LocalTime time;
    private LocalDate date;
    private String description;
    private boolean isDone;

    //constructor saat object Task baru dibuat
    public Task(String title, LocalTime time, LocalDate date) {
        if (title == null || title.trim().isEmpty()) {
            throw new IllegalArgumentException("Title cannot be empty.");
        }
        this.title = title;
        this.time = time;
        this.date = date;
        this.isDone = false;
        this.description = "";
    }
    //constructor untuk memuat object dari file
    public Task(String title, LocalTime time, LocalDate date, boolean isDone) {
        this(title, time, date);
        this.isDone = isDone;
        this.description = "";
    }

    public Task(String title, LocalTime time, LocalDate date, String description, boolean isDone) {
        this(title, time, date, isDone);
        this.description = description == null ? "" : description;
    }

    //method getter
    public String getTitle() {
        return title;
    }
    public LocalTime getTime() {
        return time;
    }
    public LocalDate getDate() {
        return date;
    }
    public boolean isDone() {
        return isDone;
    }

    public String getDescription() {
        return description;
    }

    //method setter
    public void setTitle(String title) {
        if (title == null || title.trim().isEmpty()) {
            throw new IllegalArgumentException("Title cannot be empty.");
        }
        this.title = title.trim();
    }
    public void setTime(LocalTime time) {
        this.time = time;
    }
    public void setDate(LocalDate date) {
        this.date = date;
    }
    public void markAsDone() {
        this.isDone = true;
    }

    public void setDone(boolean done) {
        this.isDone = done;
    }

    public void setDescription(String description) {
        this.description = description == null ? "" : description.trim();
    }
    

    //override toString untuk format menyimpan ke file
    @Override
    public String toString() {
        return title + ";" + time + ";" + date + ";" + description + ";" + isDone;
    }

    //method konversi dari file ke object Task
    public static Task fromFile(String line) {
        String[] parts = line.split(";");
        if(parts.length == 4){
            try {
                //local variable
                String title = parts[0];
                LocalTime time = LocalTime.parse(parts[1]);
                LocalDate date = LocalDate.parse(parts[2]);
                boolean isDone = Boolean.parseBoolean(parts[3]);
                return new Task(title, time, date, isDone);
            } catch (DateTimeParseException e) {
                System.err.println("Error parsing date/time from file: " + line);
                return null;
            } catch (Exception e) {
                System.err.println("Error parsing task line: " + line);
                return null;
            }
        } else if (parts.length >= 5) {
            try {
                String title = parts[0];
                LocalTime time = LocalTime.parse(parts[1]);
                LocalDate date = LocalDate.parse(parts[2]);
                String description = parts[3];
                boolean isDone = Boolean.parseBoolean(parts[4]);
                return new Task(title, time, date, description, isDone);
            } catch (DateTimeParseException e) {
                System.err.println("Error parsing date/time from file: " + line);
                return null;
            } catch (Exception e) {
                System.err.println("Error parsing task line: " + line);
                return null;
            }
        }
        return null;
    }
}