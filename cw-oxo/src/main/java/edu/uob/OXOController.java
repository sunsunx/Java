package edu.uob;

import java.io.Serial;
import java.io.Serializable;

public class OXOController implements Serializable {
    @Serial
    private static final long serialVersionUID = 1;
    private OXOModel gameModel;

    public OXOController(OXOModel model) {
        gameModel = model;
    }

    public void handleIncomingCommand(String command) throws OXOMoveException {

        if (gameModel.getWinner() != null || gameModel.isGameDrawn()) {
            return;
        }

        if (command.length() != 2) {
            throw new OXOMoveException.InvalidIdentifierLengthException(command.length());
        }

        command = command.toLowerCase();
        char rowChar = command.charAt(0);
        char colChar = command.charAt(1);

        if (rowChar < 'a' || rowChar > 'z') {
            throw new OXOMoveException.InvalidIdentifierCharacterException(OXOMoveException.RowOrColumn.ROW, rowChar);
        }

        if (colChar < '0' || colChar > '9') {
            throw new OXOMoveException.InvalidIdentifierCharacterException(OXOMoveException.RowOrColumn.COLUMN, colChar);
        }

        int row = rowChar - 'a';
        int col = colChar - '1';

        if (row < 0 || row >= gameModel.getNumberOfRows()) {
            throw new OXOMoveException.OutsideCellRangeException(OXOMoveException.RowOrColumn.ROW, row);
        }

        if (col < 0 || col >= gameModel.getNumberOfColumns()) {
            throw new OXOMoveException.OutsideCellRangeException(OXOMoveException.RowOrColumn.COLUMN, col);
        }

        int currentPlayer = gameModel.getCurrentPlayerNumber();
        int nextPlayer = (currentPlayer + 1) % gameModel.getNumberOfPlayers();

        if (gameModel.getCellOwner(row, col) != null) {
            throw new OXOMoveException.CellAlreadyTakenException(row, col);
        }

        gameModel.setCellOwner(row, col, gameModel.getPlayerByNumber(currentPlayer));

        //check winner
        if (checkWin_HD(gameModel.getPlayerByNumber(currentPlayer)) || checkWin_V(gameModel.getPlayerByNumber(currentPlayer))) {
            gameModel.setWinner(gameModel.getPlayerByNumber(currentPlayer));
        } else if (checkDraw()) {
            gameModel.setGameDrawn(true);
        }

        //if not, turn to next player
        gameModel.setCurrentPlayerNumber(nextPlayer);
    }

    private boolean checkWin_HD(OXOPlayer player) {
        int winNum = gameModel.getWinThreshold();
        for (int row = 0; row < gameModel.getNumberOfRows(); row++) {
            int cnt_H = 0;
            for (int col = 0; col < gameModel.getNumberOfColumns(); col++) {
                if (gameModel.getCellOwner(row, col) == player) {
                    //H
                    cnt_H++;
                    if (cnt_H == winNum) {
                        return true;
                    }
                    //D- left to right
                    if (gameModel.getNumberOfColumns() - col >= winNum && gameModel.getNumberOfRows() - row >= winNum) {
                        int cnt_L = 1;
                        for (int cntNum = 1; cntNum < winNum; cntNum++) {
                            if (gameModel.getCellOwner(row + cntNum, col + cntNum) == player) {
                                cnt_L++;
                            } else {
                                break;
                            }
                        }
                        if (cnt_L == winNum) {
                            return true;
                        }
                    }

                    //D- right to left
                    if (col + 1 >= winNum && gameModel.getNumberOfRows() - row >= winNum) {
                        int cnt_R = 1;
                        for (int cntNum = 1; cntNum < winNum; cntNum++) {
                            if (gameModel.getCellOwner(row + cntNum, col - cntNum) == player) {
                                cnt_R++;
                            } else {
                                break;
                            }
                        }
                        if (cnt_R == winNum) {
                            return true;
                        }
                    }

                } else {
                    cnt_H = 0;
                }
            }
        }
        return false;
    }

    private boolean checkWin_V(OXOPlayer player) {
        int winNum = gameModel.getWinThreshold();
        for (int col = 0; col < gameModel.getNumberOfColumns(); col++) {
            int cnt = 0;
            for (int row = 0; row < gameModel.getNumberOfRows(); row++) {
                if (gameModel.getCellOwner(row, col) == player) {
                    cnt++;
                    if (cnt == winNum) {
                        return true;
                    }
                } else {
                    cnt = 0;
                }
            }
        }
        return false;
    }

    private boolean checkDraw() {
        for (int row = 0; row < gameModel.getNumberOfRows(); row++) {
            for (int col = 0; col < gameModel.getNumberOfColumns(); col++) {
                if (gameModel.getCellOwner(row, col) == null) {
                    return false;
                }
            }
        }
        return true;
    }

    public void addRow() {
        if (gameModel.getWinner() == null && gameModel.getNumberOfRows() < 10) {
            gameModel.addRow();
            gameModel.setGameDrawn(false);
        }
    }

    public void addColumn() {
        if (gameModel.getWinner() == null && gameModel.getNumberOfColumns() < 10) {
            gameModel.addColumn();
            gameModel.setGameDrawn(false);
        }
    }

    public void removeRow() {
        int row_L = gameModel.getNumberOfRows() - 1;
        if (gameModel.getWinner() == null && !gameModel.isGameDrawn() && row_L > 2) {
            for (int col = 0; col < gameModel.getNumberOfColumns(); col++) {
                if (gameModel.getCellOwner(row_L, col) != null) {
                    return;
                }
            }
            gameModel.removeRow();
        }
    }

    public void removeColumn() {
        int col_L = gameModel.getNumberOfColumns() - 1;
        if (gameModel.getWinner() == null && !gameModel.isGameDrawn() && col_L > 2) {
            for (int row = 0; row < gameModel.getNumberOfRows(); row++) {
                if (gameModel.getCellOwner(row, col_L) != null) {
                    return;
                }
            }
            gameModel.removeColumn();
        }
    }

    public void increaseWinThreshold() {
        if (gameModel.getWinner() != null || gameModel.isGameDrawn()) {
            return;
        }
        int maxNum = Math.min(gameModel.getNumberOfRows(), gameModel.getNumberOfColumns());
        if (gameModel.getWinThreshold() < maxNum) {
            gameModel.setWinThreshold(gameModel.getWinThreshold() + 1);
        }
    }

    public void decreaseWinThreshold() {
        if (gameModel.getWinner() != null || gameModel.isGameDrawn()) {
            return;
        }
        int cnt = 0;
        for (int row = 0; row < gameModel.getNumberOfRows(); row++) {
            for (int col = 0; col < gameModel.getNumberOfColumns(); col++) {
                if (gameModel.getCellOwner(row, col) != null) {
                    cnt++;
                }
            }
        }
        if (cnt != 0) {
            return;
        }
        if (gameModel.getWinThreshold() > 3) {
            gameModel.setWinThreshold(gameModel.getWinThreshold() - 1);
        }
    }

    public void reset() {
        for (int row = 0; row < gameModel.getNumberOfRows(); row++) {
            for (int col = 0; col < gameModel.getNumberOfColumns(); col++) {
                gameModel.setCellOwner(row, col, null);
            }
        }
        gameModel.setWinner(null);
        gameModel.setGameDrawn(false);
        gameModel.setCurrentPlayerNumber(0);
    }
}
