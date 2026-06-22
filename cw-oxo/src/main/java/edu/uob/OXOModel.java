package edu.uob;

import java.io.Serial;
import java.io.Serializable;
import java.util.*;

public class OXOModel implements Serializable {
    @Serial
    private static final long serialVersionUID = 1;
    private ArrayList<ArrayList<OXOPlayer>>cells;
    private ArrayList<OXOPlayer> players;
    private int currentPlayerNumber;
    private OXOPlayer winner;
    private boolean gameDrawn;
    private int winThreshold;

    public OXOModel(int numberOfRows, int numberOfColumns, int winThresh) {
        players=new ArrayList<>();
        winThreshold = winThresh;
        cells = new ArrayList<ArrayList<OXOPlayer>>();
        for (int i = 0; i < numberOfRows; i++) {
            ArrayList<OXOPlayer> newRow = new ArrayList<OXOPlayer>();
            for (int j = 0; j < numberOfColumns; j++) {
                newRow.add(null);
            }
            cells.add(newRow);
        }
    }

    public int getNumberOfPlayers() {
        return players.size();
    }

    public void addPlayer(OXOPlayer player) {
        players.add(player);
    }

    public OXOPlayer getPlayerByNumber(int number) {
        return players.get(number);
    }

    public OXOPlayer getWinner() {
        return winner;
    }

    public void setWinner(OXOPlayer player) {
        winner = player;
    }

    public int getCurrentPlayerNumber() {
        return currentPlayerNumber;
    }

    public void setCurrentPlayerNumber(int playerNumber) {
        currentPlayerNumber = playerNumber;
    }

    public int getNumberOfRows() {
        return cells.size();
    }

    public int getNumberOfColumns() {
        return cells.get(0).size();
    }

    public OXOPlayer getCellOwner(int rowNumber, int colNumber) {
        return cells.get(rowNumber).get(colNumber);
    }

    public void setCellOwner(int rowNumber, int colNumber, OXOPlayer player) {
        cells.get(rowNumber).set(colNumber, player);
    }

    public void setWinThreshold(int winThresh) {
        winThreshold = winThresh;
    }

    public int getWinThreshold() {
        return winThreshold;
    }

    public void setGameDrawn(boolean isDrawn) {
        gameDrawn = isDrawn;
    }

    public boolean isGameDrawn() {
        return gameDrawn;
    }

    public void addRow() {
        if (2 < getNumberOfRows() && getNumberOfRows() < 9) {
            ArrayList<OXOPlayer> newRow = new ArrayList<>();
            for (int colNum = 0; colNum < getNumberOfColumns(); colNum++) {
                newRow.add(null);
            }
            cells.add(newRow);
        }
    }

    public void addColumn() {
        if (2 < getNumberOfColumns() && getNumberOfColumns() < 9) {
            for (int rowNum = 0; rowNum < getNumberOfRows(); rowNum++) {
                cells.get(rowNum).add(null);
            }
        }
    }

    public void removeRow() {
        if (3 < getNumberOfRows() && getNumberOfRows() < 9) {
            cells.remove(getNumberOfRows() - 1);
        }
    }

    public void removeColumn() {
        if (3 < getNumberOfColumns() && getNumberOfColumns() < 9) {
            int lastCol = getNumberOfColumns() - 1;
            for (int rowNum = 0; rowNum < getNumberOfRows(); rowNum++) {
                cells.get(rowNum).remove(lastCol);
            }
        }
    }
}


