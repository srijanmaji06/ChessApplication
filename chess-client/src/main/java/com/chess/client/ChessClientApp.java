package com.chess.client;

import com.chess.client.network.MessageHandler;
import com.chess.client.network.ServerConnection;
import com.chess.client.state.ClientState;
import com.chess.engine.board.ChessBoard;
import com.chess.engine.model.Piece;
import com.chess.engine.model.PieceColor;
import com.chess.engine.model.PieceType;
import com.chess.engine.model.Move;
import com.chess.engine.moves.MoveGenerator;
import com.chess.engine.ai.ChessEngine;
import com.chess.engine.pgn.PGNGenerator;
import com.google.gson.JsonArray;
import com.google.gson.JsonObject;
import javafx.application.Application;
import javafx.application.Platform;
import javafx.scene.Scene;
import javafx.scene.control.*;
import javafx.scene.layout.*;
import javafx.scene.shape.Circle;
import javafx.stage.Stage;
import javafx.geometry.Pos;
import javafx.geometry.Insets;
import java.util.List;
import java.util.ArrayList;

public class ChessClientApp extends Application implements MessageHandler {
    private Stage primaryStage;
    private ClientState currentClientState;
    private ChessBoard gameBoard;
    private MoveGenerator moveGenerator;
    private ChessEngine aiEngine;
    private String currentGameMode;
    private String currentDifficulty;
    private StackPane[][] boardSquares;
    private int selectedRow = -1;
    private int selectedCol = -1;
    private List<Move> highlightedMoves;
    private TextArea moveHistoryArea;
    
    
    private ServerConnection serverConnection;
    private boolean isAuthenticated;
    private String authenticatedUsername;
    private int authenticatedUserId;
    private int playerEloRating;
    
    
    private String currentGameId;
    private String assignedColor;
    private String opponentName;
    private int opponentElo;
    private TextArea chatArea;
    private TextField chatInputField;
    private String selectedGameFormat = "Blitz"; 
    
    
    private Label whiteTimerLabel;
    private Label blackTimerLabel;
    private int whiteTimeSeconds; 
    private int blackTimeSeconds; 
    private javafx.animation.Timeline gameTimer;
    private boolean timerRunning = false;

    public static void main(String[] args) {
        launch(args);
    }

    @Override
    public void start(Stage primaryStage) {
        this.primaryStage = primaryStage;
        this.currentClientState = ClientState.MAIN_MENU;
        this.moveGenerator = new MoveGenerator();
        this.aiEngine = new ChessEngine();
        this.highlightedMoves = new ArrayList<>();
        this.isAuthenticated = false;
        
        
        this.serverConnection = new ServerConnection(this);

        primaryStage.setTitle("Chess Application");
        
        showMainMenu();
        
        primaryStage.show();
    }

    private void showMainMenu() {
        VBox menuLayout = new VBox(20);
        menuLayout.setAlignment(Pos.CENTER);
        menuLayout.setPadding(new Insets(50));
        
        menuLayout.setStyle("-fx-background-color: #2b2b2b;");

        Label titleLabel = new Label("Chess Application");
        titleLabel.setStyle("-fx-font-size: 36px; -fx-text-fill: #ffffff; -fx-font-weight: bold;");

        Label welcomeLabel = new Label("Welcome! Select a game mode:");
        welcomeLabel.setStyle("-fx-font-size: 16px; -fx-text-fill: #cccccc;");

        Button playAIButton = new Button("Play vs AI");
        playAIButton.setPrefWidth(200);
        playAIButton.setStyle("-fx-font-size: 14px; -fx-background-color: #4a90e2; -fx-text-fill: white;");
        playAIButton.setOnAction(e -> showOfflineGame());

        Button localGameButton = new Button("Local Multiplayer");
        localGameButton.setPrefWidth(200);
        localGameButton.setStyle("-fx-font-size: 14px; -fx-background-color: #50c878; -fx-text-fill: white;");
        localGameButton.setOnAction(e -> showLocalGame());

        Button onlineButton = new Button("Play Online");
        onlineButton.setPrefWidth(200);
        onlineButton.setStyle("-fx-font-size: 14px; -fx-background-color: #ff6347; -fx-text-fill: white;");
        onlineButton.setOnAction(e -> showOnlineLobby());

        menuLayout.getChildren().addAll(
            titleLabel,
            welcomeLabel,
            playAIButton,
            localGameButton,
            onlineButton
        );

        Scene menuScene = new Scene(menuLayout, 800, 600);
        primaryStage.setScene(menuScene);
        currentClientState = ClientState.MAIN_MENU;
    }

    private void showOfflineGame() {
        VBox gameLayout = new VBox(20);
        gameLayout.setAlignment(Pos.CENTER);
        gameLayout.setPadding(new Insets(30));
        gameLayout.setStyle("-fx-background-color: #1e1e1e;");

        Label titleLabel = new Label("Play vs AI");
        titleLabel.setStyle("-fx-font-size: 28px; -fx-text-fill: #ffffff;");

        Label difficultyLabel = new Label("Select Difficulty:");
        difficultyLabel.setStyle("-fx-font-size: 16px; -fx-text-fill: #cccccc;");

        ComboBox<String> difficultySelector = new ComboBox<>();
        difficultySelector.getItems().addAll("Easy", "Medium", "Hard", "Custom");
        difficultySelector.setValue("Medium");
        difficultySelector.setPrefWidth(200);

        
        Label customDifficultyLabel = new Label("Enter Custom Difficulty Level:");
        customDifficultyLabel.setStyle("-fx-font-size: 14px; -fx-text-fill: #cccccc;");
        customDifficultyLabel.setVisible(false);

        TextField customDifficultyField = new TextField();
        customDifficultyField.setPromptText("Enter any positive number. Higher than 20 makes AI slow");
        customDifficultyField.setPrefWidth(200);
        customDifficultyField.setVisible(false);

        
        difficultySelector.setOnAction(e -> {
            boolean isCustom = "Custom".equals(difficultySelector.getValue());
            customDifficultyLabel.setVisible(isCustom);
            customDifficultyField.setVisible(isCustom);
        });

        Button startGameButton = new Button("Start Game");
        startGameButton.setPrefWidth(200);
        startGameButton.setStyle("-fx-font-size: 14px; -fx-background-color: #4a90e2; -fx-text-fill: white;");
        startGameButton.setOnAction(e -> {
            String selectedDifficulty = difficultySelector.getValue();
            
            
            if ("Custom".equals(selectedDifficulty)) {
                String customInput = customDifficultyField.getText().trim();
                if (customInput.isEmpty()) {
                    Alert alert = new Alert(Alert.AlertType.WARNING);
                    alert.setTitle("Invalid Input");
                    alert.setHeaderText("Custom difficulty required");
                    alert.setContentText("Please enter a positive number\nhigher = stronger AI\nAI gets slow above 20");
                    alert.showAndWait();
                    return;
                }
                
                try {
                    int customLevel = Integer.parseInt(customInput);
                    if (customLevel < 1) {
                        Alert alert = new Alert(Alert.AlertType.WARNING);
                        alert.setTitle("Invalid Input");
                        alert.setHeaderText("Invalid difficulty level");
                        alert.setContentText("Please enter a positive number (1 or higher)");
                        alert.showAndWait();
                        return;
                    }
                    selectedDifficulty = String.valueOf(customLevel);
                } catch (NumberFormatException ex) {
                    Alert alert = new Alert(Alert.AlertType.WARNING);
                    alert.setTitle("Invalid Input");
                    alert.setHeaderText("Invalid input format");
                    alert.setContentText("Please enter a valid positive number");
                    alert.showAndWait();
                    return;
                }
            }
            
            showChessBoard("AI", selectedDifficulty);
        });

        Button backButton = new Button("Back to Menu");
        backButton.setPrefWidth(200);
        backButton.setStyle("-fx-font-size: 14px; -fx-background-color: #888888; -fx-text-fill: white;");
        backButton.setOnAction(e -> showMainMenu());

        gameLayout.getChildren().addAll(
            titleLabel,
            difficultyLabel,
            difficultySelector,
            customDifficultyLabel,
            customDifficultyField,
            startGameButton,
            backButton
        );

        Scene gameScene = new Scene(gameLayout, 800, 600);
        primaryStage.setScene(gameScene);
        currentClientState = ClientState.OFFLINE_GAME;
    }

    private void showLocalGame() {
        showChessBoard("Local", "None");
    }

    private void showOnlineLobby() {
        
        if (!isAuthenticated) {
            showLoginScreen();
            return;
        }
        
        
        VBox lobbyLayout = new VBox(20);
        lobbyLayout.setAlignment(Pos.CENTER);
        lobbyLayout.setPadding(new Insets(30));
        lobbyLayout.setStyle("-fx-background-color: #2b2b2b;");

        Label titleLabel = new Label("Online Lobby");
        titleLabel.setStyle("-fx-font-size: 28px; -fx-text-fill: #ffffff;");
        
        Label welcomeLabel = new Label("Welcome, " + authenticatedUsername + "!");
        welcomeLabel.setStyle("-fx-font-size: 18px; -fx-text-fill: #cccccc;");
        
        Label eloLabel = new Label("Your Rating: " + playerEloRating);
        eloLabel.setStyle("-fx-font-size: 16px; -fx-text-fill: #4a90e2;");

        Label statusLabel = new Label("Click 'Join Queue' to find an opponent");
        statusLabel.setStyle("-fx-font-size: 14px; -fx-text-fill: #cccccc;");

        
        Label formatLabel = new Label("Select Game Format:");
        formatLabel.setStyle("-fx-font-size: 14px; -fx-text-fill: #ffffff;");
        
        ComboBox<String> formatSelector = new ComboBox<>();
        formatSelector.getItems().addAll("Bullet", "Blitz", "Rapid", "Classical");
        formatSelector.setValue("Blitz");
        formatSelector.setPrefWidth(200);
        formatSelector.setOnAction(e -> selectedGameFormat = formatSelector.getValue());

        Button joinQueueButton = new Button("Join Queue");
        joinQueueButton.setPrefWidth(200);
        joinQueueButton.setStyle("-fx-font-size: 14px; -fx-background-color: #50c878; -fx-text-fill: white;");
        joinQueueButton.setOnAction(e -> {
            serverConnection.sendJoinQueue(selectedGameFormat);
            statusLabel.setText("Searching for opponent in " + selectedGameFormat + "...");
            statusLabel.setStyle("-fx-font-size: 14px; -fx-text-fill: #ff9500;");
            joinQueueButton.setDisable(true);
            currentClientState = ClientState.WAITING_IN_QUEUE;
        });
        
        Button leaderboardButton = new Button("View Leaderboard");
        leaderboardButton.setPrefWidth(200);
        leaderboardButton.setStyle("-fx-font-size: 14px; -fx-background-color: #4a90e2; -fx-text-fill: white;");
        leaderboardButton.setOnAction(e -> {
            
            if (currentClientState == ClientState.WAITING_IN_QUEUE) {
                serverConnection.sendLeaveQueue();
            }
            serverConnection.sendLeaderboardRequest();
        });

        Button backButton = new Button("Back to Menu");
        backButton.setPrefWidth(200);
        backButton.setStyle("-fx-font-size: 14px; -fx-background-color: #888888; -fx-text-fill: white;");
        backButton.setOnAction(e -> {
            
            if (currentClientState == ClientState.WAITING_IN_QUEUE) {
                serverConnection.sendLeaveQueue();
            }
            showMainMenu();
        });

        lobbyLayout.getChildren().addAll(
            titleLabel,
            welcomeLabel,
            eloLabel,
            statusLabel,
            formatLabel,
            formatSelector,
            joinQueueButton,
            leaderboardButton,
            backButton
        );

        Scene lobbyScene = new Scene(lobbyLayout, 800, 600);
        primaryStage.setScene(lobbyScene);
        currentClientState = ClientState.LOBBY;
    }
    
    private void showLoginScreen() {
        VBox loginLayout = new VBox(15);
        loginLayout.setAlignment(Pos.CENTER);
        loginLayout.setPadding(new Insets(30));
        loginLayout.setStyle("-fx-background-color: #2b2b2b;");

        Label titleLabel = new Label("Login to Play Online");
        titleLabel.setStyle("-fx-font-size: 28px; -fx-text-fill: #ffffff;");
        
        Label statusLabel = new Label("");
        statusLabel.setStyle("-fx-font-size: 14px; -fx-text-fill: #ff6347;");

        TextField usernameField = new TextField();
        usernameField.setPromptText("Username");
        usernameField.setMaxWidth(250);

        PasswordField passwordField = new PasswordField();
        passwordField.setPromptText("Password");
        passwordField.setMaxWidth(250);

        Button loginButton = new Button("Login");
        loginButton.setPrefWidth(250);
        loginButton.setStyle("-fx-font-size: 14px; -fx-background-color: #50c878; -fx-text-fill: white;");
        loginButton.setOnAction(e -> {
            String username = usernameField.getText();
            String password = passwordField.getText();
            
            if (username.isEmpty() || password.isEmpty()) {
                statusLabel.setText("Please enter username and password");
                return;
            }
            
            
            if (!serverConnection.isConnected()) {
                boolean connected = serverConnection.connect("localhost", 5000);
                if (!connected) {
                    statusLabel.setText("Failed to connect to server");
                    return;
                }
            }
            
            serverConnection.sendLoginRequest(username, password);
            statusLabel.setText("Logging in...");
            statusLabel.setStyle("-fx-font-size: 14px; -fx-text-fill: #4a90e2;");
            loginButton.setDisable(true);
            currentClientState = ClientState.LOGGING_IN;
        });
        
        Button registerButton = new Button("Register New Account");
        registerButton.setPrefWidth(250);
        registerButton.setStyle("-fx-font-size: 14px; -fx-background-color: #4a90e2; -fx-text-fill: white;");
        registerButton.setOnAction(e -> showRegistrationScreen());

        Button backButton = new Button("Back to Menu");
        backButton.setPrefWidth(250);
        backButton.setStyle("-fx-font-size: 14px; -fx-background-color: #888888; -fx-text-fill: white;");
        backButton.setOnAction(e -> showMainMenu());

        loginLayout.getChildren().addAll(
            titleLabel,
            statusLabel,
            usernameField,
            passwordField,
            loginButton,
            registerButton,
            backButton
        );

        Scene loginScene = new Scene(loginLayout, 800, 600);
        primaryStage.setScene(loginScene);
        currentClientState = ClientState.LOGIN;
    }
    
    private void showRegistrationScreen() {
        VBox registerLayout = new VBox(15);
        registerLayout.setAlignment(Pos.CENTER);
        registerLayout.setPadding(new Insets(30));
        registerLayout.setStyle("-fx-background-color: #2b2b2b;");

        Label titleLabel = new Label("Register New Account");
        titleLabel.setStyle("-fx-font-size: 28px; -fx-text-fill: #ffffff;");
        
        Label statusLabel = new Label("");
        statusLabel.setStyle("-fx-font-size: 14px; -fx-text-fill: #ff6347;");

        TextField usernameField = new TextField();
        usernameField.setPromptText("Username");
        usernameField.setMaxWidth(250);

        PasswordField passwordField = new PasswordField();
        passwordField.setPromptText("Password");
        passwordField.setMaxWidth(250);

        Button registerSubmitButton = new Button("Register");
        registerSubmitButton.setPrefWidth(250);
        registerSubmitButton.setStyle("-fx-font-size: 14px; -fx-background-color: #50c878; -fx-text-fill: white;");
        registerSubmitButton.setOnAction(e -> {
            String username = usernameField.getText();
            String password = passwordField.getText();
            String email = "";
            String country = "";
            
            if (username.isEmpty() || password.isEmpty()) {
                statusLabel.setText("Username and password are required");
                return;
            }
            
            
            if (!serverConnection.isConnected()) {
                boolean connected = serverConnection.connect("localhost", 5000);
                if (!connected) {
                    statusLabel.setText("Failed to connect to server");
                    return;
                }
            }
            
            serverConnection.sendRegisterRequest(username, password, email, country);
            statusLabel.setText("Registering...");
            statusLabel.setStyle("-fx-font-size: 14px; -fx-text-fill: #4a90e2;");
            registerSubmitButton.setDisable(true);
            currentClientState = ClientState.REGISTERING;
        });

        Button backButton = new Button("Back to Login");
        backButton.setPrefWidth(250);
        backButton.setStyle("-fx-font-size: 14px; -fx-background-color: #888888; -fx-text-fill: white;");
        backButton.setOnAction(e -> showLoginScreen());

        registerLayout.getChildren().addAll(
            titleLabel,
            statusLabel,
            usernameField,
            passwordField,
            registerSubmitButton,
            backButton
        );

        Scene registerScene = new Scene(registerLayout, 800, 600);
        primaryStage.setScene(registerScene);
        currentClientState = ClientState.REGISTERING;
    }

    private void showChessBoard(String gameMode, String difficulty) {
        BorderPane boardLayout = new BorderPane();
        boardLayout.setStyle("-fx-background-color: #1e1e1e;");

        
        this.currentGameMode = gameMode;
        this.currentDifficulty = difficulty;

        
        gameBoard = new ChessBoard();
        boardSquares = new StackPane[8][8];
        selectedRow = -1;
        selectedCol = -1;

        
        GridPane chessGrid = new GridPane();
        chessGrid.setAlignment(Pos.CENTER);
        
        int squareSize = 70;
        
        
        boolean isPlayerBlack = "Online".equals(gameMode) && "black".equalsIgnoreCase(assignedColor);

        for (int row = 0; row < 8; row = row + 1) {
            for (int col = 0; col < 8; col = col + 1) {
                
                int displayRow = isPlayerBlack ? (7 - row) : row;
                int displayCol = isPlayerBlack ? (7 - col) : col;
                
                StackPane square = new StackPane();
                square.setPrefSize(squareSize, squareSize);
                
                boolean isLightSquare = (row + col) % 2 == 0;
                String squareColor = isLightSquare ? "#f0d9b5" : "#b58863";
                square.setStyle("-fx-background-color: " + squareColor + ";");
                
                
                boardSquares[row][col] = square;
                
                
                Piece piece = gameBoard.getPieceAt(row, col);
                if (piece != null) {
                    Label pieceLabel = new Label(getPieceSymbol(piece));
                    pieceLabel.setStyle("-fx-font-size: 40px; -fx-text-fill: " + 
                        (piece.isWhite() ? "#ffffff" : "#000000") + ";");
                    square.getChildren().add(pieceLabel);
                }
                
                
                final int finalRow = row;
                final int finalCol = col;
                square.setOnMouseClicked(e -> handleSquareClick(finalRow, finalCol));
                
                
                square.setOnMouseEntered(e -> {
                    if (selectedRow != finalRow || selectedCol != finalCol) {
                        square.setStyle(square.getStyle() + "; -fx-cursor: hand;");
                    }
                });
                
                chessGrid.add(square, displayCol, displayRow);
            }
        }

        
        VBox sidePanel = new VBox(15);
        sidePanel.setPadding(new Insets(20));
        sidePanel.setStyle("-fx-background-color: #2b2b2b;");
        sidePanel.setPrefWidth(250);

        Label gameModeLabel = new Label("Mode: " + gameMode);
        gameModeLabel.setStyle("-fx-font-size: 16px; -fx-text-fill: #ffffff;");

        Label difficultyDisplayLabel = new Label("Difficulty: " + difficulty);
        difficultyDisplayLabel.setStyle("-fx-font-size: 14px; -fx-text-fill: #cccccc;");

        
        VBox timerBox = new VBox(10);
        timerBox.setStyle("-fx-border-color: #444444; -fx-border-width: 1; -fx-padding: 10;");
        
        whiteTimerLabel = new Label("White: 10:00");
        whiteTimerLabel.setStyle("-fx-font-size: 14px; -fx-text-fill: #ffffff;");
        
        blackTimerLabel = new Label("Black: 10:00");
        blackTimerLabel.setStyle("-fx-font-size: 14px; -fx-text-fill: #000000; -fx-background-color: #cccccc; -fx-padding: 5;");
        
        timerBox.getChildren().addAll(whiteTimerLabel, blackTimerLabel);
        
        
        if ("Online".equals(gameMode)) {
            sidePanel.getChildren().add(timerBox);
        }

        Label moveHistoryLabel = new Label("Move History:");
        moveHistoryLabel.setStyle("-fx-font-size: 14px; -fx-text-fill: #ffffff;");

        moveHistoryArea = new TextArea();
        moveHistoryArea.setPrefHeight(200);
        moveHistoryArea.setEditable(false);
        moveHistoryArea.setPromptText("Moves will appear here...");

        Button resignButton = new Button("Resign");
        resignButton.setPrefWidth(200);
        resignButton.setStyle("-fx-background-color: #ff6347; -fx-text-fill: white;");
        resignButton.setOnAction(e -> {
            Alert confirmAlert = new Alert(Alert.AlertType.CONFIRMATION);
            confirmAlert.setTitle("Resign");
            confirmAlert.setHeaderText("Are you sure you want to resign?");
            confirmAlert.showAndWait().ifPresent(response -> {
                if (response == ButtonType.OK) {
                    
                    if ("Online".equals(currentGameMode) && currentGameId != null) {
                        serverConnection.sendResign(currentGameId);
                    }
                    showMainMenu();
                }
            });
        });

        Button drawOfferButton = new Button("Offer Draw");
        drawOfferButton.setPrefWidth(200);
        drawOfferButton.setStyle("-fx-background-color: #4a90e2; -fx-text-fill: white;");
        drawOfferButton.setOnAction(e -> {
            
            if ("Online".equals(currentGameMode) && currentGameId != null) {
                serverConnection.sendDrawOffer(currentGameId);
                Alert infoAlert = new Alert(Alert.AlertType.INFORMATION);
                infoAlert.setTitle("Draw Offer");
                infoAlert.setHeaderText("Draw offer sent to opponent");
                infoAlert.setContentText("Waiting for opponent's response...");
                infoAlert.show();
            }
        });

        Button backToMenuButton = new Button("Back to Menu");
        backToMenuButton.setPrefWidth(200);
        backToMenuButton.setStyle("-fx-background-color: #888888; -fx-text-fill: white;");
        backToMenuButton.setOnAction(e -> {
            
            if ("Online".equals(currentGameMode) && currentGameId != null) {
                Alert exitAlert = new Alert(Alert.AlertType.WARNING);
                exitAlert.setTitle("Cannot Leave Game");
                exitAlert.setHeaderText("You are in an active online game!");
                exitAlert.setContentText("You must either resign or offer a draw to leave the game.\n\nWhat would you like to do?");
                
                ButtonType resignButtonType = new ButtonType("Resign");
                ButtonType drawButtonType = new ButtonType("Offer Draw");
                ButtonType cancelButtonType = new ButtonType("Cancel", ButtonBar.ButtonData.CANCEL_CLOSE);
                
                exitAlert.getButtonTypes().setAll(resignButtonType, drawButtonType, cancelButtonType);
                
                exitAlert.showAndWait().ifPresent(response -> {
                    if (response == resignButtonType) {
                        serverConnection.sendResign(currentGameId);
                        showMainMenu();
                    } else if (response == drawButtonType) {
                        serverConnection.sendDrawOffer(currentGameId);
                        Alert infoAlert = new Alert(Alert.AlertType.INFORMATION);
                        infoAlert.setTitle("Draw Offer");
                        infoAlert.setHeaderText("Draw offer sent to opponent");
                        infoAlert.setContentText("Waiting for opponent's response...\nYou can continue playing while waiting.");
                        infoAlert.show();
                    }
                    
                });
            } else {
                
                showMainMenu();
            }
        });

        sidePanel.getChildren().addAll(
            gameModeLabel,
            difficultyDisplayLabel,
            moveHistoryLabel,
            moveHistoryArea,
            resignButton,
            drawOfferButton,
            backToMenuButton
        );

        boardLayout.setCenter(chessGrid);
        boardLayout.setRight(sidePanel);

        Scene boardScene = new Scene(boardLayout, 1050, 650);
        primaryStage.setScene(boardScene);
        currentClientState = ClientState.IN_GAME;
        
        
        startGameTimer();
    }

    
    private String getPieceSymbol(Piece piece) {
        PieceType type = piece.getPieceType();
        PieceColor color = piece.getPieceColor();
        
        if (color == PieceColor.WHITE) {
            switch (type) {
                case KING: return "♔";
                case QUEEN: return "♕";
                case ROOK: return "♖";
                case BISHOP: return "♗";
                case KNIGHT: return "♘";
                case PAWN: return "♙";
                default: return "?";
            }
        } else {
            switch (type) {
                case KING: return "♚";
                case QUEEN: return "♛";
                case ROOK: return "♜";
                case BISHOP: return "♝";
                case KNIGHT: return "♞";
                case PAWN: return "♟";
                default: return "?";
            }
        }
    }

    private void showSettings() {
        VBox settingsLayout = new VBox(20);
        settingsLayout.setAlignment(Pos.CENTER);
        settingsLayout.setPadding(new Insets(30));
        settingsLayout.setStyle("-fx-background-color: #2b2b2b;");

        Label titleLabel = new Label("Settings");
        titleLabel.setStyle("-fx-font-size: 28px; -fx-text-fill: #ffffff;");

        Label themeLabel = new Label("Board Theme:");
        themeLabel.setStyle("-fx-font-size: 16px; -fx-text-fill: #cccccc;");

        ComboBox<String> themeSelector = new ComboBox<>();
        themeSelector.getItems().addAll("Wood (Classic)", "Blue", "Green", "Brown", "Gray", "Pink");
        themeSelector.setValue("Wood (Classic)");
        themeSelector.setPrefWidth(200);

        Label pieceSetLabel = new Label("Piece Set:");
        pieceSetLabel.setStyle("-fx-font-size: 16px; -fx-text-fill: #cccccc;");

        ComboBox<String> pieceSetSelector = new ComboBox<>();
        pieceSetSelector.getItems().addAll("Classic", "Neo", "8-bit", "Modern");
        pieceSetSelector.setValue("Classic");
        pieceSetSelector.setPrefWidth(200);

        CheckBox soundCheckbox = new CheckBox("Enable Sound Effects");
        soundCheckbox.setSelected(true);
        soundCheckbox.setStyle("-fx-text-fill: #ffffff;");

        CheckBox animationCheckbox = new CheckBox("Enable Animations");
        animationCheckbox.setSelected(true);
        animationCheckbox.setStyle("-fx-text-fill: #ffffff;");

        Button saveButton = new Button("Save Settings");
        saveButton.setPrefWidth(200);
        saveButton.setStyle("-fx-background-color: #50c878; -fx-text-fill: white;");
        saveButton.setOnAction(e -> {
            Alert infoAlert = new Alert(Alert.AlertType.INFORMATION);
            infoAlert.setTitle("Settings");
            infoAlert.setHeaderText("Settings saved successfully!");
            infoAlert.showAndWait();
        });

        Button backButton = new Button("Back to Menu");
        backButton.setPrefWidth(200);
        backButton.setStyle("-fx-background-color: #888888; -fx-text-fill: white;");
        backButton.setOnAction(e -> showMainMenu());

        settingsLayout.getChildren().addAll(
            titleLabel,
            themeLabel,
            themeSelector,
            pieceSetLabel,
            pieceSetSelector,
            soundCheckbox,
            animationCheckbox,
            saveButton,
            backButton
        );

        Scene settingsScene = new Scene(settingsLayout, 800, 600);
        primaryStage.setScene(settingsScene);
        currentClientState = ClientState.SETTINGS;
    }

    
    private void handleSquareClick(int row, int col) {
        Piece clickedPiece = gameBoard.getPieceAt(row, col);
        PieceColor currentPlayer = gameBoard.getActivePlayerColor();
        
        
        if ("AI".equals(currentGameMode) && currentPlayer == PieceColor.BLACK) {
            return;
        }

        
        if ("Online".equals(currentGameMode)) {
            
            boolean isPlayerWhite = "white".equalsIgnoreCase(assignedColor);
            boolean isWhiteTurn = (currentPlayer == PieceColor.WHITE);
            
            
            if ((isPlayerWhite && !isWhiteTurn) || (!isPlayerWhite && isWhiteTurn)) {
                return; 
            }
        }
        
        
        if (selectedRow == -1) {
            
            if (clickedPiece != null && clickedPiece.getPieceColor() == currentPlayer) {
                selectPiece(row, col);
            }
        } else {
            
            Move moveToMake = null;
            for (Move move : highlightedMoves) {
                if (move.getEndRow() == row && move.getEndCol() == col) {
                    moveToMake = move;
                    break;
                }
            }
            
            if (moveToMake != null) {
                
                Piece movingPiece = gameBoard.getPieceAt(selectedRow, selectedCol);
                if (movingPiece.getPieceType() == PieceType.PAWN) {
                    if ((movingPiece.isWhite() && row == 0) || (movingPiece.isBlack() && row == 7)) {
                        
                        PieceType promotionType = showPromotionDialog();
                        moveToMake.setPromotionPieceType(promotionType);
                    }
                }
                
                executeMove(moveToMake);
            } else if (clickedPiece != null && clickedPiece.getPieceColor() == currentPlayer) {
                
                clearHighlights();
                selectPiece(row, col);
            } else {
                
                clearHighlights();
                selectedRow = -1;
                selectedCol = -1;
            }
        }
    }

    
    private void selectPiece(int row, int col) {
        selectedRow = row;
        selectedCol = col;
        
        
        List<Move> allLegalMoves = moveGenerator.generateLegalMoves(gameBoard);
        highlightedMoves = new ArrayList<>();
        
        for (Move move : allLegalMoves) {
            if (move.getStartRow() == row && move.getStartCol() == col) {
                highlightedMoves.add(move);
            }
        }
        
        highlightLegalMoves();
    }

    
    private void highlightLegalMoves() {
        
        StackPane selectedSquare = boardSquares[selectedRow][selectedCol];
        boolean isLight = (selectedRow + selectedCol) % 2 == 0;
        String baseColor = isLight ? "#f0d9b5" : "#b58863";
        selectedSquare.setStyle("-fx-background-color: " + baseColor + "; -fx-border-color: yellow; -fx-border-width: 3px;");
        
        
        for (Move move : highlightedMoves) {
            int destRow = move.getEndRow();
            int destCol = move.getEndCol();
            StackPane destSquare = boardSquares[destRow][destCol];
            
            
            Circle moveIndicator = new Circle(10);
            moveIndicator.setFill(javafx.scene.paint.Color.rgb(0, 255, 0, 0.5));
            destSquare.getChildren().add(moveIndicator);
        }
    }

    
    private void clearHighlights() {
        for (int row = 0; row < 8; row = row + 1) {
            for (int col = 0; col < 8; col = col + 1) {
                StackPane square = boardSquares[row][col];
                boolean isLight = (row + col) % 2 == 0;
                String baseColor = isLight ? "#f0d9b5" : "#b58863";
                square.setStyle("-fx-background-color: " + baseColor + ";");
                
                
                square.getChildren().removeIf(node -> node instanceof Circle);
            }
        }
    }

    
    private void executeMove(Move move) {
        
        gameBoard.makeMove(move);
        
        
        clearHighlights();
        selectedRow = -1;
        selectedCol = -1;
        updateBoardUI();
        
        
        String moveText = move.toAlgebraicNotation();
        moveHistoryArea.appendText(moveText + "\n");
        
        
        if ("Online".equals(currentGameMode) && currentGameId != null) {
            
            String fromSquare = convertToAlgebraic(move.getStartRow(), move.getStartCol());
            String toSquare = convertToAlgebraic(move.getEndRow(), move.getEndCol());
            String promotion = move.getPromotionPieceType() != null ? 
                move.getPromotionPieceType().toString().toLowerCase() : null;
            
            serverConnection.sendMove(currentGameId, fromSquare, toSquare, promotion);
        }
        
        
        if (checkGameOver()) {
            return;
        }
        
        
        if ("AI".equals(currentGameMode) && gameBoard.getActivePlayerColor() == PieceColor.BLACK) {
            makeAIMove();
        }
    }
    
    
    private String convertToAlgebraic(int row, int col) {
        char file = (char)('a' + col);
        int rank = 8 - row;
        return "" + file + rank;
    }

    
    private void updateBoardUI() {
        for (int row = 0; row < 8; row = row + 1) {
            for (int col = 0; col < 8; col = col + 1) {
                StackPane square = boardSquares[row][col];
                
                
                square.getChildren().removeIf(node -> node instanceof Label);
                
                
                Piece piece = gameBoard.getPieceAt(row, col);
                if (piece != null) {
                    Label pieceLabel = new Label(getPieceSymbol(piece));
                    pieceLabel.setStyle("-fx-font-size: 40px; -fx-text-fill: " + 
                        (piece.isWhite() ? "#ffffff" : "#000000") + ";");
                    square.getChildren().add(pieceLabel);
                }
            }
        }
    }

    
    private void makeAIMove() {
        
        new Thread(() -> {
            try {
                
                Thread.sleep(500);
                
                int depth = ChessEngine.getDepthForDifficulty(currentDifficulty);
                Move aiMove = aiEngine.getBestMove(gameBoard, depth);
                
                
                Platform.runLater(() -> {
                    if (aiMove != null) {
                        gameBoard.makeMove(aiMove);
                        updateBoardUI();
                        
                        
                        String moveText = aiMove.toAlgebraicNotation();
                        moveHistoryArea.appendText(moveText + " (AI)\n");
                        
                        
                        checkGameOver();
                    }
                });
            } catch (Exception e) {
                e.printStackTrace();
            }
        }).start();
    }

    
    private boolean checkGameOver() {
        List<Move> legalMoves = moveGenerator.generateLegalMoves(gameBoard);
        
        if (legalMoves.isEmpty()) {
            
            PieceColor currentPlayer = gameBoard.getActivePlayerColor();
            String winner = currentPlayer.opposite().toString();
            
            Alert alert = new Alert(Alert.AlertType.INFORMATION);
            alert.setTitle("Game Over");
            
            
            
            alert.setHeaderText(currentPlayer + " has no legal moves!");
            alert.setContentText("Game Over - " + winner + " wins!");
            alert.showAndWait();
            
            
            if ("Online".equals(currentGameMode) && currentGameId != null) {
                serverConnection.sendGameOver(currentGameId, winner, "CHECKMATE", "");
            }
            
            
            showMainMenu();
            
            return true;
        }
        
        return false;
    }

    
    private PieceType showPromotionDialog() {
        ChoiceDialog<String> dialog = new ChoiceDialog<>("Queen", "Queen", "Rook", "Bishop", "Knight");
        dialog.setTitle("Pawn Promotion");
        dialog.setHeaderText("Your pawn has reached the end!");
        dialog.setContentText("Promote to:");
        
        String result = dialog.showAndWait().orElse("Queen");
        
        switch (result) {
            case "Rook":
                return PieceType.ROOK;
            case "Bishop":
                return PieceType.BISHOP;
            case "Knight":
                return PieceType.KNIGHT;
            default:
                return PieceType.QUEEN;
        }
    }
    
    
    
    @Override
    public void handleLoginSuccess(JsonObject payloadData) {
        this.isAuthenticated = true;
        this.authenticatedUserId = payloadData.get("userId").getAsInt();
        this.authenticatedUsername = payloadData.get("username").getAsString();
        this.playerEloRating = payloadData.get("elo").getAsInt();
        
        System.out.println("Login successful: " + authenticatedUsername);
        showOnlineLobby();
    }
    
    @Override
    public void handleLoginFailure(JsonObject payloadData) {
        String reason = payloadData.get("reason").getAsString();
        
        Alert alert = new Alert(Alert.AlertType.ERROR);
        alert.setTitle("Login Failed");
        alert.setHeaderText("Login failed");
        alert.setContentText(reason);
        alert.showAndWait();
        
        showLoginScreen();
    }
    
    @Override
    public void handleRegisterSuccess(JsonObject payloadData) {
        Alert alert = new Alert(Alert.AlertType.INFORMATION);
        alert.setTitle("Registration Successful");
        alert.setHeaderText("Account created!");
        alert.setContentText("You can now login with your credentials.");
        alert.showAndWait();
        
        showLoginScreen();
    }
    
    @Override
    public void handleRegisterFailure(JsonObject payloadData) {
        String reason = payloadData.get("reason").getAsString();
        
        Alert alert = new Alert(Alert.AlertType.ERROR);
        alert.setTitle("Registration Failed");
        alert.setHeaderText("Registration failed");
        alert.setContentText(reason);
        alert.showAndWait();
        
        showRegistrationScreen();
    }
    
    @Override
    public void handleGameStart(JsonObject payloadData) {
        this.currentGameId = payloadData.get("gameId").getAsString();
        this.opponentName = payloadData.get("opponentName").getAsString();
        this.opponentElo = payloadData.get("opponentElo").getAsInt();
        this.assignedColor = payloadData.get("yourColor").getAsString();
        
        System.out.println("Game started: " + currentGameId + " as " + assignedColor);
        
        
        showChessBoard("Online", "None");
    }
    
    @Override
    public void handleMove(JsonObject payloadData) {
        
        String fromSquare = payloadData.get("from").getAsString();
        String toSquare = payloadData.get("to").getAsString();
        
        
        int fromRow = 8 - Character.getNumericValue(fromSquare.charAt(1));
        int fromCol = fromSquare.charAt(0) - 'a';
        int toRow = 8 - Character.getNumericValue(toSquare.charAt(1));
        int toCol = toSquare.charAt(0) - 'a';
        
        
        List<Move> legalMoves = moveGenerator.generateLegalMoves(gameBoard);
        Move moveToMake = null;
        
        for (Move move : legalMoves) {
            if (move.getStartRow() == fromRow && move.getStartCol() == fromCol &&
                move.getEndRow() == toRow && move.getEndCol() == toCol) {
                moveToMake = move;
                break;
            }
        }
        
        if (moveToMake != null) {
            
            if (payloadData.has("promotion") && !payloadData.get("promotion").isJsonNull()) {
                String promotionType = payloadData.get("promotion").getAsString().toUpperCase();
                moveToMake.setPromotionPieceType(PieceType.valueOf(promotionType));
            }
            
            gameBoard.makeMove(moveToMake);
            updateBoardUI();
            
            String moveText = moveToMake.toAlgebraicNotation();
            moveHistoryArea.appendText(moveText + "\n");
            
            checkGameOver();
        }
    }
    
@Override
public void handleGameOver(JsonObject payloadData) {
    String winner = payloadData.get("winner").getAsString();
    String reason = payloadData.get("reason").getAsString();
    
    
    if (payloadData.has("yourNewElo") && !payloadData.get("yourNewElo").isJsonNull()) {
        int oldElo = playerEloRating;
        playerEloRating = payloadData.get("yourNewElo").getAsInt();  
        int eloChange = playerEloRating - oldElo;
        
        Alert alert = new Alert(Alert.AlertType.INFORMATION);
        alert.setTitle("Game Over");
        alert.setHeaderText("Game has ended");
        
        String message = "Result: ";
        if ("DRAW".equals(winner)) {
            message = message + "Draw";
        } else {
            message = message + winner + " wins";
        }
        message = message + "\nReason: " + reason;
        message = message + "\n\nYour Rating: " + oldElo + " → " + playerEloRating;
        message = message + " (" + (eloChange >= 0 ? "+" : "") + eloChange + ")";
        
        alert.setContentText(message);
        alert.showAndWait();
    }

    showMainMenu();
}
    
    @Override
    public void handleResign(JsonObject payloadData) {
        Alert alert = new Alert(Alert.AlertType.INFORMATION);
        alert.setTitle("Opponent Resigned");
        alert.setHeaderText("Your opponent has resigned");
        alert.setContentText("You win!");
        alert.showAndWait();
        
        showMainMenu();
    }
    
    @Override
    public void handleDrawOffer(JsonObject payloadData) {
        Alert alert = new Alert(Alert.AlertType.CONFIRMATION);
        alert.setTitle("Draw Offer");
        alert.setHeaderText("Your opponent offers a draw");
        alert.setContentText("Do you accept?");
        
        alert.showAndWait().ifPresent(response -> {
            boolean accepted = response == ButtonType.OK;
            serverConnection.sendDrawResponse(currentGameId, accepted);
            
            if (accepted) {
                
                
                serverConnection.sendGameOver(currentGameId, "DRAW", "AGREEMENT", "");
            }
        });
    }
    
    @Override
    public void handleDrawResponse(JsonObject payloadData) {
        boolean accepted = payloadData.get("accepted").getAsBoolean();
        
        if (accepted) {
            Alert alert = new Alert(Alert.AlertType.INFORMATION);
            alert.setTitle("Draw Accepted");
            alert.setHeaderText("Draw offer accepted");
            alert.setContentText("Game ends in a draw");
            alert.showAndWait();
            
            showMainMenu();
        } else {
            Alert alert = new Alert(Alert.AlertType.INFORMATION);
            alert.setTitle("Draw Declined");
            alert.setHeaderText("Draw offer declined");
            alert.setContentText("Continue playing");
            alert.show();
        }
    }
    
    @Override
    public void handleChat(JsonObject payloadData) {
        String message = payloadData.get("message").getAsString();
        
        if (chatArea != null) {
            chatArea.appendText("Opponent: " + message + "\\n");
        }
    }
    
    @Override
    public void handleLeaderboardResponse(JsonObject payloadData) {
        JsonArray topPlayers = payloadData.getAsJsonArray("topPlayers");
        
        VBox leaderboardLayout = new VBox(15);
        leaderboardLayout.setAlignment(Pos.CENTER);
        leaderboardLayout.setPadding(new Insets(30));
        leaderboardLayout.setStyle("-fx-background-color: #2b2b2b;");
        
        Label titleLabel = new Label("Leaderboard - Top Players");
        titleLabel.setStyle("-fx-font-size: 28px; -fx-text-fill: #ffffff;");
        
        TextArea leaderboardArea = new TextArea();
        leaderboardArea.setEditable(false);
        leaderboardArea.setPrefHeight(400);
        
        StringBuilder leaderboardText = new StringBuilder();
        for (int i = 0; i < topPlayers.size(); i = i + 1) {
            JsonObject player = topPlayers.get(i).getAsJsonObject();
            String username = player.get("username").getAsString();
            int elo = player.get("elo").getAsInt();
            leaderboardText.append((i + 1) + ". " + username + " - " + elo + "\n");
        }
        leaderboardArea.setText(leaderboardText.toString());
        
        Button backButton = new Button("Back to Lobby");
        backButton.setPrefWidth(200);
        backButton.setStyle("-fx-background-color: #888888; -fx-text-fill: white;");
        backButton.setOnAction(e -> showOnlineLobby());
        
        leaderboardLayout.getChildren().addAll(titleLabel, leaderboardArea, backButton);
        
        Scene leaderboardScene = new Scene(leaderboardLayout, 800, 600);
        primaryStage.setScene(leaderboardScene);
    }
    
    @Override
    public void handleError(JsonObject payloadData) {
        String errorMessage = payloadData.get("message").getAsString();
        
        Alert alert = new Alert(Alert.AlertType.ERROR);
        alert.setTitle("Server Error");
        alert.setHeaderText("An error occurred");
        alert.setContentText(errorMessage);
        alert.showAndWait();
    }
    
    @Override
    public void handleDisconnected() {
        Alert alert = new Alert(Alert.AlertType.ERROR);
        alert.setTitle("Disconnected");
        alert.setHeaderText("Connection lost");
        alert.setContentText("Disconnected from server");
        alert.showAndWait();
        this.isAuthenticated = false;
        showMainMenu();
    }

    
    private void initializeTimerByFormat() {
        switch (selectedGameFormat) {
            case "Bullet":
                whiteTimeSeconds = 180; 
                blackTimeSeconds = 180;
                break;
            case "Blitz":
                whiteTimeSeconds = 300; 
                blackTimeSeconds = 300;
                break;
            case "Rapid":
                whiteTimeSeconds = 900; 
                blackTimeSeconds = 900;
                break;
            case "Classical":
                whiteTimeSeconds = 1800; 
                blackTimeSeconds = 1800;
                break;
            default:
                whiteTimeSeconds = 600; 
                blackTimeSeconds = 600;
        }
        updateTimerDisplay();
    }

    
    private void startGameTimer() {
        if ("Online".equals(currentGameMode)) {
            
            initializeTimerByFormat();

            timerRunning = true;

            
            gameTimer = new javafx.animation.Timeline(
                new javafx.animation.KeyFrame(
                    javafx.util.Duration.seconds(1),
                    event -> updateGameTimer()
                )
            );
            gameTimer.setCycleCount(javafx.animation.Animation.INDEFINITE);
            gameTimer.play();
        }
    }

    
    private void updateGameTimer() {
        if (!timerRunning) {
            return;
        }
        
        
        PieceColor currentPlayer = gameBoard.getActivePlayerColor();
        if (currentPlayer == PieceColor.WHITE) {
            whiteTimeSeconds = whiteTimeSeconds - 1;
        } else {
            blackTimeSeconds = blackTimeSeconds - 1;
        }
        
        
        updateTimerDisplay();
        
        
        if (whiteTimeSeconds <= 0 || blackTimeSeconds <= 0) {
            stopGameTimer();
            handleTimeOut();
        }
    }
    
    
    private void updateTimerDisplay() {
        int whiteMinutes = whiteTimeSeconds / 60;
        int whiteSeconds = whiteTimeSeconds % 60;
        whiteTimerLabel.setText(String.format("White: %d:%02d", whiteMinutes, whiteSeconds));
        
        int blackMinutes = blackTimeSeconds / 60;
        int blackSeconds = blackTimeSeconds % 60;
        blackTimerLabel.setText(String.format("Black: %d:%02d", blackMinutes, blackSeconds));
    }
    
    
    private void stopGameTimer() {
        if (gameTimer != null) {
            gameTimer.stop();
            timerRunning = false;
        }
    }
    
    
    private void handleTimeOut() {
        String winner = whiteTimeSeconds <= 0 ? "Black" : "White";
        
        Alert alert = new Alert(Alert.AlertType.INFORMATION);
        alert.setTitle("Time Out");
        alert.setHeaderText("Time has run out!");
        alert.setContentText(winner + " wins by timeout!");
        alert.showAndWait();
        
        if ("Online".equals(currentGameMode) && currentGameId != null) {
            serverConnection.sendGameOver(currentGameId, winner, "TIMEOUT", "");
        }
        
        showMainMenu();
    }
}