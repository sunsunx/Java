package edu.uob;

import java.io.BufferedReader;
import java.io.BufferedWriter;
import java.io.File;
import java.io.IOException;
import java.io.InputStreamReader;
import java.io.OutputStreamWriter;
import java.net.ServerSocket;
import java.net.Socket;
import java.nio.file.Paths;
import java.nio.file.Files;
import java.util.*;

/**
 * This class implements the DB server.
 */
public class DBServer {

    private static final char END_OF_TRANSMISSION = 4;
    private String storageFolderPath;

    public static void main(String args[]) throws IOException {
        DBServer server = new DBServer();
        server.blockingListenOn(8888);
    }

    /**
     * KEEP this signature otherwise we won't be able to mark your submission correctly.
     */
    public DBServer() {
        storageFolderPath = Paths.get("databases").toAbsolutePath().toString();
        try {
            // Create the database storage folder if it doesn't already exist !
            Files.createDirectories(Paths.get(storageFolderPath));
        } catch (IOException ioe) {
            System.out.println("Can't seem to create database storage folder " + storageFolderPath);
        }
    }

    /**
     * KEEP this signature (i.e. {@code edu.uob.DBServer.handleCommand(String)}) otherwise we won't be
     * able to mark your submission correctly.
     *
     * <p>This method handles all incoming DB commands and carries out the required actions.
     */
    public String handleCommand(String command) {
        // TODO implement your server logic here
        try {
            java.util.List<String> tokens = tokenise(command);

            if (tokens.isEmpty()) {
                return "[ERROR] empty";
            }

            String cmd = tokens.get(0).toUpperCase();
            switch (cmd) {
                case "USE":
                    return Use(tokens);
                case "CREATE":
                    return Create(tokens);
                case "INSERT":
                    return Insert(tokens);
                case "SELECT":
                    return Select(tokens);
                case "UPDATE":
                    return Update(tokens);
                case "ALTER":
                    return Alter(tokens);
                case "DELETE":
                    return Delete(tokens);
                case "DROP":
                    return Drop(tokens);
                case "JOIN":
                    return Join(tokens);
                default:
                    return "[ERROR] wrong command";
            }
        } catch (Exception e) {
            return "[ERROR] wrong command";
        }
    }

    private List<String> tokenise(String input) {
        List<String> tokens = new ArrayList<>();
        if (input == null || input.trim().isEmpty()) {
            return tokens;
        }

        String spacesInput = input
                .replace("(", " ( ")
                .replace(")", " ) ")
                .replace(",", " , ")
                .replace(";", " ; ")
                .replace("=", " = ")
                .replace(">", " > ")
                .replace("<", " < ")
                .replace("!", " ! ");

        spacesInput = spacesInput
                .replace(" =  = ", " == ")
                .replace(" >  = ", " >= ")
                .replace(" <  = ", " <= ")
                .replace(" !  = ", " != ");

        //remove unrelavent word
        String clean = spacesInput.trim().replaceAll("\\s+", " ");
        //split by space
        String[] parts = clean.split(" ");
        //check the token is not empty
        for (String part : parts) {
            if (!part.isEmpty()) {
                tokens.add(part);
            }
        }
        return tokens;
    }

    private String curDataName = "";
    private Database curDatabase = null;

    //use+name
    private String Use(java.util.List<String> tokens) {
        if (tokens.size() < 2) {
            return "[ERROR] Use: wrong format";
        }
        String tableName = tokens.get(1).toLowerCase();

        File doc = new File(storageFolderPath + File.separator + tableName);
        if (doc.exists() && doc.isDirectory()) {
            curDataName = tableName;
            curDatabase = new Database(tableName, doc);
            return "[OK] Use";
        } else {
            return "[ERROR] Use: cannot find";
        }
    }

    //create+thing (database/table) +name
    private String Create(java.util.List<String> tokens) {

        if (tokens.size() < 3) {
            return "[ERROR] create: wrong format";
        }
        String createType = tokens.get(1).toLowerCase();
        String name = tokens.get(2).toLowerCase();

        //make sure database exist or not
        if (createType.equalsIgnoreCase("DATABASE")) {
            return CreateDatabase(name);
        } else if (createType.equalsIgnoreCase("TABLE")) {
            return CreateTable(name, tokens);
        } else {
            return "[ERROR] create_unknown";
        }
    }

    //insert+ where(into) + users + values+ data
    private String Insert(java.util.List<String> tokens) {
        if (noDatabase()) {
            return "[ERROR] USE a database first";
        }
        if (tokens.size() < 5) {
            return "[ERROR] insert: wrong format";
        }

        String tableName = tokens.get(2).toLowerCase();
        Table targetTable = curDatabase.getTable(tableName);

        if (targetTable == null) {
            return "[ERROR] Insert:cannot find the table";
        }

        List<String> insertVal = new ArrayList<>();

        int insertStart = tokens.indexOf("(") + 1;
        int insertEnd = tokens.indexOf(")");

        if (insertStart == 0 || insertEnd == -1 || insertStart >= insertEnd) {
            return "[ERROR] Insert:wrong format";
        }

        for (int i = insertStart; i < insertEnd; i++) {
            String token = tokens.get(i);

            if (!token.equals(",")) {
                insertVal.add(removeQuotes(token));
            }
        }
        targetTable.addRow(insertVal);
        targetTable.saveToFile();

        return "[OK]Insert: entry " + curDataName;
    }

    //select + which column+ from + table name
    private String Select(java.util.List<String> tokens) {
        if (noDatabase()) {
            return "[ERROR] USE a database first";
        }
        if (tokens.size() < 4) {
            return "[ERROR] Select: wrong format";
        }

        int fromLocation = findWord(tokens, "FROM");
        int whereLocation = findWord(tokens, "WHERE");
        ;

        if (fromLocation == -1 || fromLocation + 1 >= tokens.size()) {
            return "[ERROR] Select: wrong target location";
        }

        String tableName = tokens.get(fromLocation + 1).toLowerCase();
        Table targetTable = curDatabase.getTable(tableName);

        if (targetTable == null) {
            return "[ERROR] Select: cannot find the table";
        }

        List<List<String>> corRow = new ArrayList<>();
        for (List<String> row : targetTable.getRow()) {
            boolean keepRow = true;

            if (whereLocation != -1 && whereLocation + 3 < tokens.size()) {
                String arrName = tokens.get(whereLocation + 1);
                String operator = tokens.get(whereLocation + 2);
                String arrList = tokens.get(whereLocation + 3);
                arrList = removeQuotes(arrList);

                int arrNameLocation = targetTable.getCol().indexOf(arrName);
                if (arrNameLocation == -1 || !evaluateCondition(row.get(arrNameLocation), operator, arrList)) {
                    keepRow = false;
                }
            }
            if (keepRow) {
                corRow.add(row);
            }
        }

        List<String> selectCol = new ArrayList<>();

        if (tokens.get(1).equals("*")) {
            selectCol = targetTable.getCol();
        } else {
            for (int i = 1; i < fromLocation; i++) {
                String word = tokens.get(i);

                if (!word.equals(",")) {
                    selectCol.add(word);
                }
            }
        }
        return SortingTable(targetTable, selectCol, corRow);
    }

    private String Update(java.util.List<String> tokens) {

        if (noDatabase()) {
            return "[ERROR] USE a database first";
        }

        if (tokens.size() < 10) {
            return "[ERROR] Update: wrong format";
        }

        int setLocation = findWord(tokens, "SET");
        int whereLocation = findWord(tokens, "WHERE");

        if (setLocation == -1 || whereLocation == -1) {
            return "[ERROR] Update: missing word";
        }

        String tableName = tokens.get(1).toLowerCase();
        String targetCol = tokens.get(3);     //revised col
        String newValue = removeQuotes(tokens.get(5));      //new value

        String condCol = tokens.get(7);
        String operator = tokens.get(8);
        String condValue = removeQuotes(tokens.get(9));

        if (targetCol.equalsIgnoreCase("id")) {
            return "[ERROR] Cannot update ID column";
        }

        Table targetTable = curDatabase.getTable(tableName);
        if (targetTable == null) return "[ERROR] Update: cannot find the table " + tableName;

        int targetColIndex = targetTable.getCol().indexOf(targetCol);
        int condColIndex = targetTable.getCol().indexOf(condCol);
        if (targetColIndex == -1 || condColIndex == -1) {
            return "[ERROR] Update: column not found";
        }

        for (List<String> row : targetTable.getRow()) {
            if (evaluateCondition(row.get(condColIndex), operator, condValue)) {
                row.set(targetColIndex, newValue);
            }
        }

        targetTable.saveToFile();
        return "[OK] Update successful on table: " + tableName;
    }

    private String Alter(java.util.List<String> tokens) {
        if (noDatabase()) {
            return "[ERROR] USE a database first";
        }

        if (tokens.size() < 5) {
            return "[ERROR] Alter: wrong format";
        }

        if (!tokens.get(1).equalsIgnoreCase("TABLE")) {
            return "[ERROR] Alter_TABLE ";
        }

        String tableName = tokens.get(2).toLowerCase();
        String alterType = tokens.get(3);
        String alterCol = tokens.get(4);

        if (alterType.equalsIgnoreCase("DROP") && alterCol.equalsIgnoreCase("id")) {
            return "[ERROR] Alter: Cannot drop the ID column";
        }

        Table alterTableName = curDatabase.getTable(tableName);
        if (alterTableName == null) {
            return "[ERROR] cannot find the table" + tableName;
        }

        if (alterType.equals("ADD")) {
            alterTableName.addCol(alterCol);
        } else if (alterType.equals("DROP")) {
            alterTableName.dropCol(alterCol);
        }

        alterTableName.saveToFile();
        return "[OK] Alter: the table" + tableName;
    }

    private String Delete(java.util.List<String> tokens) {
        if (noDatabase()) {
            return "[ERROR] USE a database first";
        }

        if (tokens.size() < 7) {
            return "[ERROR] Delete: wrong format";
        }

        if (!tokens.get(1).equalsIgnoreCase("FROM")) {
            return "[ERROR] Delete_FROM ";
        }
        if (!tokens.get(3).equalsIgnoreCase("WHERE")) {
            return "[ERROR] Delete_WHERE ";
        }

        String tableName = tokens.get(2).toLowerCase();
        Table targetTable = curDatabase.getTable(tableName);
        if (targetTable == null) return "[ERROR] Delete: cannot find the table";

        String whereCol = tokens.get(4);
        String operator = tokens.get(5);
        String whereValue = removeQuotes(tokens.get(6));

        int condColIndex = targetTable.getCol().indexOf(whereCol);
        if (condColIndex == -1) return "[ERROR] Delete: column not found";

        List<List<String>> rows = targetTable.getRow();
        Iterator<List<String>> iterator = rows.iterator();
        while (iterator.hasNext()) {
            List<String> row = iterator.next();
            if (evaluateCondition(row.get(condColIndex), operator, whereValue)) {
                iterator.remove();
            }
        }
        targetTable.saveToFile();

        return "[OK] Delete: the database" + tableName;
    }

    private String Drop(java.util.List<String> tokens) {
        if (tokens.size() < 3) return "[ERROR] Drop: wrong format";

        String dropType = tokens.get(1);
        String dropName = tokens.get(2).toLowerCase();

        if (dropType.equalsIgnoreCase("DATABASE")) {
            return DropDatabase(dropName);
        } else if (dropType.equalsIgnoreCase("TABLE")) {
            return DropTable(dropName);
        } else {
            return "[ERROR] Drop: unknown type " + dropType;
        }
    }

    private String Join(java.util.List<String> tokens) {
        if (noDatabase()) {
            return "[ERROR] USE a database first";
        }

        if (tokens.size() < 8) {
            return "[ERROR] Join: wrong format";
        }

        String firstTableName = tokens.get(1).toLowerCase();
        String secondTableName = tokens.get(3).toLowerCase();
        String firstAttName = tokens.get(5);
        String secondAttName = tokens.get(7);

        Table firstTable = curDatabase.getTable(firstTableName);
        Table secondTable = curDatabase.getTable(secondTableName);


        if (!tokens.get(2).equalsIgnoreCase("AND") ||
                !tokens.get(4).equalsIgnoreCase("ON") ||
                !tokens.get(6).equalsIgnoreCase("AND")) {
            return "[ERROR] wrong format ";
        }

        if (firstTableName.equals("") || secondTableName.equals("")) {
            return "[ERROR] Join : empty table";
        }

        int firstCol = firstTable.getCol().indexOf(firstAttName);
        int secondCol = secondTable.getCol().indexOf(secondAttName);

        if (firstCol == -1 || secondCol == -1) {
            return "[ERROR] Join : cannot find the column";
        }

        StringBuilder result = new StringBuilder();
        result.append("[OK]\n");

        result.append("id");

        for (String col : firstTable.getCol()) {
            result.append("\t").append(firstTableName).append(".").append(col);
        }

        for (String col : secondTable.getCol()) {
            result.append("\t").append(secondTableName).append(".").append(col);
        }
        result.append("\n");

        int newId = 1;

        for (List<String> firstRow : firstTable.getRow()) {
            for (List<String> secondRow : secondTable.getRow()) {
                if (firstRow.get(firstCol).equals(secondRow.get(secondCol))) {
                    result.append(newId);
                    for (String val : firstRow) {
                        result.append("\t").append(val);
                    }
                    for (String val : secondRow) {
                        result.append("\t").append(val);
                    }
                    result.append("\n");
                    newId++;
                }
            }
        }
        return "[OK] Join: the database/table" + firstTableName + " and " + secondTableName;
    }

//  === Methods below handle networking aspects of the project - you will not need to change these ! ===

    public void blockingListenOn(int portNumber) throws IOException {
        try (ServerSocket s = new ServerSocket(portNumber)) {
            System.out.println("Server listening on port " + portNumber);
            while (!Thread.interrupted()) {
                try {
                    blockingHandleConnection(s);
                } catch (IOException e) {
                    System.err.println("Server encountered a non-fatal IO error:");
                    e.printStackTrace();
                    System.err.println("Continuing...");
                }
            }
        }
    }

    private void blockingHandleConnection(ServerSocket serverSocket) throws IOException {
        try (Socket s = serverSocket.accept();
             BufferedReader reader = new BufferedReader(new InputStreamReader(s.getInputStream()));
             BufferedWriter writer = new BufferedWriter(new OutputStreamWriter(s.getOutputStream()))) {

            System.out.println("Connection established: " + serverSocket.getInetAddress());
            while (!Thread.interrupted()) {
                String incomingCommand = reader.readLine();
                System.out.println("Received message: " + incomingCommand);
                String result = handleCommand(incomingCommand);
                writer.write(result);
                writer.write("\n" + END_OF_TRANSMISSION + "\n");
                writer.flush();
            }
        }
    }

    private String SortingTable(Table table, List<String> selectCol, List<List<String>> sortingRow) {
        StringBuilder printTable = new StringBuilder();
        printTable.append("[OK]\n");
        printTable.append(String.join("\t", selectCol)).append("\n");

        for (List<String> row : sortingRow) {
            List<String> printRow = new ArrayList<>();
            for (String colName : selectCol) {
                int colIndex = table.getCol().indexOf(colName);
                if (colIndex != -1) {
                    printRow.add(row.get(colIndex));
                }
            }
            printTable.append(String.join("\t", printRow)).append("\n");
        }
        return printTable.toString();

    }

    private String CreateDatabase(String dbName) {
        File newDatabase = new File(storageFolderPath + File.separator + dbName);
        if (newDatabase.exists()) return "[ERROR] create_newDatabase_exist";

        newDatabase.mkdir();
        curDataName = dbName;
        curDatabase = new Database(dbName, newDatabase);
        return "[OK] create database";
    }

    private String CreateTable(String tableName, java.util.List<String> tokens) {
        if (noDatabase()) {
            return "[ERROR] USE a database first"
                ;}

        File newTable = new File(storageFolderPath + File.separator + curDataName + File.separator + tableName + ".tab");
        if (newTable.exists()) {
            return "[ERROR] create_newTable_exist";
        }

        try {
            Table newTableFile = new Table(tableName, newTable);
            if (tokens.size() > 3 && tokens.contains("(")) {
                int start = tokens.indexOf("(") + 1;
                int end = tokens.indexOf(")");
                for (int i = start; i < end; i++) {
                    if (!tokens.get(i).equals(",")) {
                        newTableFile.addCol(tokens.get(i));
                    }
                }
            }
            curDatabase.addTable(tableName, newTableFile);
            newTableFile.saveToFile();
            return "[OK] create_newTable";
        } catch (Exception e) {
            return "[ERROR] create_newTable";
        }
    }

    private String DropDatabase(String dbName) {
        File databaseFolder = new File(storageFolderPath + File.separator + dbName);

        if (!databaseFolder.exists()) {
            return "[ERROR] Drop: database not found";
        }

        File[] files = databaseFolder.listFiles();
        if (files != null) {
            for (File file : files) {
                file.delete();
            }
        }
        databaseFolder.delete();

        if (curDatabase != null && curDatabase.getDatabaseName().equals(dbName)) {
            curDatabase = null;
            curDataName = "";
        }
        return "[OK] Drop database: " + dbName;
    }

    private String DropTable(String tableName) {
        if (noDatabase()) {
            return "[ERROR] USE a database first";
        }

        File tableFile = new File(storageFolderPath + File.separator + curDataName + File.separator + tableName + ".tab");

        if (!tableFile.exists()) {
            return "[ERROR] Drop: table not found";
        }

        tableFile.delete();
        curDatabase.dropTable(tableName);

        return "[OK] Drop table: " + tableName;
    }

    private boolean evaluateCondition(String rowValue, String operator, String targetValue) {
        if (operator.equals("==")) {
            return rowValue.equals(targetValue);
        }
        if (operator.equals("!=")) {
            return !rowValue.equals(targetValue);
        }
        if (operator.equalsIgnoreCase("LIKE")) {
            return rowValue.contains(targetValue);
        }

        try {
            float rowNum = Float.parseFloat(rowValue);
            float targetNum = Float.parseFloat(targetValue);
            switch (operator) {
                case ">":
                    return rowNum > targetNum;
                case ">=":
                    return rowNum >= targetNum;
                case "<":
                    return rowNum < targetNum;
                case "<=":
                    return rowNum <= targetNum;
                default:
                    return false;
            }
        } catch (NumberFormatException e) {
            return false;
        }
    }

    private String removeQuotes(String value) {
        if (value != null && value.startsWith("'") && value.endsWith("'")) {
            return value.substring(1, value.length() - 1);
        }
        return value;
    }

    private int findWord(List<String> tokens, String word) {
        for (int i = 0; i < tokens.size(); i++) {
            if (tokens.get(i).equalsIgnoreCase(word)) {
                return i;
            }
        }
        return -1;
    }

    private boolean noDatabase() {
        return curDataName.equals("") || curDatabase == null;
    }
}
