package edu.uob;

import java.io.*;
import java.util.ArrayList;
import java.util.List;

public class Table {
    private String tableName;
    private File tableFile;

    private List<String> columns;
    private List<List<String>> rows;

    private int nextId;

    public Table(String tableName, File tableFile) {
        this.tableName = tableName;
        this.tableFile = tableFile;
        this.columns = new ArrayList<>();
        this.rows = new ArrayList<>();
        this.nextId = 1;

        //file exists or not
        if (this.tableFile.exists()) {
            try {
                loadFromFile();
            } catch (IOException e) {
                System.out.println("Error " + e.getMessage());
            }
        } else {
            this.columns.add("id");  //if not,create a column for id
        }
    }

    private void loadFromFile() throws IOException {
        BufferedReader loadFile = new BufferedReader(new FileReader(tableFile));
        String firstLine = loadFile.readLine();

        if (firstLine != null && !firstLine.trim().isEmpty()) {
            String[] colArray = firstLine.split("\t");  // use \t to cut the string
            for (String col : colArray) {
                this.columns.add(col);
            }
        }

        String line;
        while ((line = loadFile.readLine()) != null) { //keep loading until end of file
            if (line.trim().isEmpty()) continue; //skip the line if the line is empty

            String[] rowArray = line.split("\t");
            List<String> newRowData = new ArrayList<>();  //create a new row
            for (String rowData : rowArray) {
                newRowData.add(rowData);  // put the thing which be token
            }
            this.rows.add(newRowData);

            try {
                int curId = Integer.parseInt(newRowData.get(0));
                if (curId >= this.nextId) {
                    this.nextId = curId + 1;
                }
            } catch (NumberFormatException e) {
            }
        }
        loadFile.close();
    }


    public void addRow(List<String> values) {
        List<String> newRow = new ArrayList<>();
        newRow.add(Integer.toString(this.nextId));
        nextId++;
        newRow.addAll(values);
        this.rows.add(newRow);
    }

    public void addCol(String colName) {
        this.columns.add(colName);
        for (List<String> row : this.rows) {
            row.add("");
        }
    }

    public void dropCol(String colName) {
        int colIndex = this.columns.indexOf(colName);    // reply which col
        if (colIndex != -1) {  //cannot find the col , return -1
            this.columns.remove(colIndex);
            for (List<String> row : this.rows) {
                row.remove(colIndex);
            }
        }
    }

    public List<String> getCol() {
        return this.columns;
    }

    public List<List<String>> getRow() {
        return this.rows;
    }

    public void saveToFile() {
        try (BufferedWriter saveFile = new BufferedWriter(new FileWriter(this.tableFile))) {
            String headerLine = String.join("\t", this.columns);
            saveFile.write(headerLine + "\n");

            for (List<String> row : this.rows) {
                String rowLine = String.join("\t", row);
                saveFile.write(rowLine + "\n");
            }
        } catch (IOException e) {
            System.err.println("error" + e.getMessage());
        }
    }


}


