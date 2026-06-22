package edu.uob;

import java.io.File;
import java.util.HashMap;

public class Database {
    private String databaseName;
    private File databaseFolder;

    private HashMap<String, Table> tables;

    public Database(String databaseName, File databaseFolder) {
        this.databaseName = databaseName;
        this.databaseFolder = databaseFolder;
        this.tables = new HashMap<>();

        //folder exists or not
        if (this.databaseFolder.exists()) {
            loadTablesFromFolder();
        } else {
            this.databaseFolder.mkdirs();
        }
    }

    private void loadTablesFromFolder() {
        File[] files = this.databaseFolder.listFiles();
        if (files != null) {
            for (File file : files) {   //check each one
                if (file.isFile() && file.getName().endsWith(".tab")) {
                    String tableName = file.getName().replace(".tab", "");
                    Table loadedTable = new Table(tableName, file);
                    this.tables.put(tableName, loadedTable);
                }
            }
        }
    }

    public void addTable(String tableName, Table newTable) {
        this.tables.put(tableName, newTable);
    }

    public void dropTable(String tableName) {
        this.tables.remove(tableName);
    }

    public Table getTable(String tableName) {
        return this.tables.get(tableName);
    }

    public String getDatabaseName(){
        return this.databaseName;
    }
}