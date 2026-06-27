package bcoloringapp;

import java.awt.BasicStroke;
import java.awt.Color;
import java.awt.Font;
import java.awt.Graphics;
import java.awt.Graphics2D;
import java.awt.Point;
import java.awt.RenderingHints;
import java.util.Arrays;
import javax.swing.JPanel;

/**
 * Interface graphique pour la visualisation de la coloration de graphe (B-Coloring)
 * via un algorithme génétique.
 */
public class BColoringApp extends JPanel {
    
    // --- Constantes globales et de style ---
    public static final int MAX_VERTICES = 200;
    private static final int DEFAULT_FIXED_VERTICES = 30;
    
    private static final Color[] COLOR_PALETTE = {
        new Color(230, 57, 70),  new Color(42, 157, 143), new Color(29, 53, 87),
        new Color(244, 162, 97), new Color(155, 93, 229), new Color(0, 180, 216),
        new Color(143, 45, 86),  new Color(56, 176, 0),   new Color(255, 183, 3),
        new Color(72, 12, 168),  new Color(232, 93, 4),   new Color(64, 61, 57),
        new Color(38, 70, 83),   new Color(138, 43, 226), new Color(0, 150, 136),
        new Color(255, 112, 67), new Color(74, 20, 140),  new Color(3, 169, 244),
        new Color(139, 195, 74), new Color(255, 235, 59), new Color(233, 30, 99),
        new Color(156, 39, 176), new Color(63, 81, 181),  new Color(0, 230, 118),
        new Color(255, 145, 0),  new Color(121, 85, 72),  new Color(158, 158, 158),
        new Color(0, 77, 64),    new Color(118, 255, 3),  new Color(213, 0, 0)
    };

    // --- Variables d'état du graphe (Encapsulées) ---
    private static boolean[][] adjMatrix = new boolean[MAX_VERTICES][MAX_VERTICES];
    private static Individual bestSolution;
    private static int currentGeneration = 0;
    private static int actualVerticesToDraw = DEFAULT_FIXED_VERTICES;
    private static int maxDegree = 0;

    // --- Coordonnées des nœuds ---
    private final int[] nodeX = new int[MAX_VERTICES];
    private final int[] nodeY = new int[MAX_VERTICES];

    public BColoringApp() {
        initializeFixedPositions();
    }

    /**
     * Initialise les positions graphiques figées pour les 30 premiers sommets.
     */
    private void initializeFixedPositions() {
        int[][] positions = {
            {80, 150}, {170, 70}, {170, 160}, {150, 240}, {70, 260},
            {170, 340}, {60, 360}, {250, 300}, {280, 200}, {330, 120},
            {400, 210}, {420, 150}, {370, 290}, {480, 100}, {600, 180},
            {550, 270}, {630, 80}, {740, 140}, {750, 220}, {680, 290},
            {600, 360}, {690, 410}, {560, 440}, {400, 380}, {660, 490},
            {420, 520}, {320, 590}, {410, 620}, {500, 590}, {600, 550}
        };

        for (int i = 0; i < positions.length; i++) {
            setNodePosition(i, positions[i][0], positions[i][1]);
        }
    }

    private void setNodePosition(int index, int x, int y) {
        if (index >= 0 && index < MAX_VERTICES) {
            nodeX[index] = x;
            nodeY[index] = y;
        }
    }

    public static void reinitialiserMatrice() {
        for (boolean[] row : adjMatrix) {
            Arrays.fill(row, false);
        }
        bestSolution = null;
        currentGeneration = 0;
    }

    /**
     * Détecte si un sommet est un pivot.
     * Correction : Utilise .getGenes() pour respecter l'encapsulation.
     */
    private boolean estSommetPivot(int vertex, Individual solution) {
        if (solution == null || solution.getGenes() == null || vertex >= solution.getGenes().length) {
            return false;
        }

        int targetColor = solution.getGenes()[vertex];
        boolean[] neighborColors = new boolean[COLOR_PALETTE.length];

        // Étape 1 : Marquer les couleurs présentes chez les voisins
        for (int neighbor = 0; neighbor < actualVerticesToDraw; neighbor++) {
            if (adjMatrix[vertex][neighbor]) {
                int neighborColor = solution.getGenes()[neighbor];
                if (neighborColor != targetColor && neighborColor < neighborColors.length) {
                    neighborColors[neighborColor] = true;
                }
            }
        }

        // Étape 2 : Vérifier la contrainte du B-Coloring
        for (int c = 0; c < solution.getGenes().length; c++) {
            if (c != targetColor && c < neighborColors.length && !neighborColors[c]) {
                return false;
            }
        }
        return true;
    }

    /**
     * Calcule la position graphique (X, Y) d'un sommet.
     */
    private Point getVertexPosition(int index, int centerX, int centerY, int radius) {
        if (index < DEFAULT_FIXED_VERTICES && nodeX[index] != 0) {
            return new Point(nodeX[index], nodeY[index]);
        }
        double angle = 2 * Math.PI * index / actualVerticesToDraw;
        int x = centerX + (int) (radius * Math.cos(angle));
        int y = centerY + (int) (radius * Math.sin(angle));
        return new Point(x, y);
    }

    @Override
    protected void paintComponent(Graphics g) {
        super.paintComponent(g);
        Graphics2D g2 = (Graphics2D) g;
        g2.setRenderingHint(RenderingHints.KEY_ANTIALIASING, RenderingHints.VALUE_ANTIALIAS_ON);

        // Fond blanc de l'application
        g2.setColor(Color.WHITE);
        g2.fillRect(0, 0, getWidth(), getHeight());

        int centerX = getWidth() / 2;
        int centerY = getHeight() / 2;
        int radius = Math.min(getWidth(), getHeight()) / 2 - 60;

        // Étape 1 : Dessin des arêtes
        g2.setColor(new Color(140, 140, 140, 160));
        g2.setStroke(new BasicStroke(1));
        
        for (int i = 0; i < actualVerticesToDraw; i++) {
            for (int j = i + 1; j < actualVerticesToDraw; j++) {
                if (adjMatrix[i][j]) {
                    Point p1 = getVertexPosition(i, centerX, centerY, radius);
                    Point p2 = getVertexPosition(j, centerX, centerY, radius);
                    g2.drawLine(p1.x, p1.y, p2.x, p2.y);
                }
            }
        }

        // Étape 2 : Dessin des sommets (Sécurisé contre les NullPointer)
        int nodeSize = actualVerticesToDraw > 40 ? 22 : 32;
        
        for (int i = 0; i < actualVerticesToDraw; i++) {
            Point p = getVertexPosition(i, centerX, centerY, radius);
            boolean hasSolution = (bestSolution != null && bestSolution.getGenes() != null && i < bestSolution.getGenes().length);
            
            int colorIndex = hasSolution ? bestSolution.getGenes()[i] : 0;
            boolean isPivot = hasSolution && estSommetPivot(i, bestSolution);

            if (isPivot) {
                drawPivotNode(g2, p.x, p.y, nodeSize, i + 1);
            } else {
                drawRegularNode(g2, p.x, p.y, nodeSize, i + 1, colorIndex);
            }
        }

        // Étape 3 : Informations textuelles du bandeau
        g2.setColor(Color.BLACK);
        g2.setFont(new Font("Arial", Font.BOLD, 14));
        g2.drawString("Visualisation - Algorithme Génétique (" + actualVerticesToDraw + " sommets)", 20, 30);
    }

    private void drawPivotNode(Graphics2D g2, int x, int y, int size, int displayId) {
        int offsetSize = size + 6;
        g2.setColor(Color.RED);
        g2.fillOval(x - (offsetSize / 2), y - (offsetSize / 2), offsetSize, offsetSize);
        g2.setColor(Color.BLACK);
        g2.setStroke(new BasicStroke(3));
        g2.drawOval(x - (offsetSize / 2), y - (offsetSize / 2), offsetSize, offsetSize);
        
        g2.setFont(new Font("Arial", Font.BOLD, 14));
        String label = "★" + displayId;
        int widthOffset = g2.getFontMetrics().stringWidth(label) / 2;
        g2.drawString(label, x - widthOffset, y + 5);
    }

    private void drawRegularNode(Graphics2D g2, int x, int y, int size, int displayId, int colorIndex) {
        g2.setColor(COLOR_PALETTE[colorIndex % COLOR_PALETTE.length]);
        g2.fillOval(x - size / 2, y - size / 2, size, size);
        g2.setColor(Color.BLACK);
        g2.setStroke(new BasicStroke(1));
        g2.drawOval(x - size / 2, y - size / 2, size, size);
        
        int fontSize = actualVerticesToDraw > 40 ? 10 : 12;
        g2.setFont(new Font("Arial", Font.BOLD, fontSize));
        String label = String.valueOf(displayId);
        int widthOffset = g2.getFontMetrics().stringWidth(label) / 2;
        int heightOffset = actualVerticesToDraw > 40 ? 4 : 5;
        g2.drawString(label, x - widthOffset, y + heightOffset);
    }

    // --- Getters et Setters pour l'encapsulation de l'IHM ---
    public static boolean[][] getAdjMatrix() { return adjMatrix; }
    public static void setAdjMatrix(boolean[][] matrix) { adjMatrix = matrix; }
    public static Individual getBestSolution() { return bestSolution; }
    public static void setBestSolution(Individual solution) { bestSolution = solution; }
    public static int getCurrentGeneration() { return currentGeneration; }
    public static void setCurrentGeneration(int gen) { currentGeneration = gen; }
    public static int getActualVerticesToDraw() { return actualVerticesToDraw; }
    public static void setActualVerticesToDraw(int vertices) { actualVerticesToDraw = vertices; }
    public static int getMaxDegree() { return maxDegree; }
    public static void setMaxDegree(int degree) { maxDegree = degree; }
}
