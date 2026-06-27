package bcoloringapp;

import java.awt.BorderLayout;
import java.awt.Font;
import java.awt.GridLayout;
import java.io.File;
import java.nio.file.Files;
import java.util.stream.Stream;
import javax.swing.BorderFactory;
import javax.swing.JButton;
import javax.swing.JFileChooser;
import javax.swing.JFrame;
import javax.swing.JLabel;
import javax.swing.JOptionPane;
import javax.swing.JPanel;
import javax.swing.JScrollPane;
import javax.swing.JSlider;
import javax.swing.JTextArea;
import javax.swing.JTextField;
import javax.swing.SwingUtilities;

/**
 * Interface graphique principale (IHM) pour l'application de B-Coloring.
 * Gère les configurations utilisateurs, les déclenchements de l'algorithme génétique
 * et l'affichage analytique des résultats.
 */
public class GeneticUI extends JFrame {
    
    private final JButton importButton, runButton, showGraphButton, saveButton, verifyButton, loadButton;
    private final JSlider crossoverSlider, mutationSlider, generationSlider;
    private final JTextField verticesField, colorsField, popSizeField, edgesField;
    private final JTextArea resultArea;
    private final JLabel fileLabel, execTimeLabel;
    private final BColoringApp graphPanel;
    private GeneticAlgorithm ga;

    public GeneticUI() {
        super("b-Coloration avec Algorithme Génétique");
        setDefaultCloseOperation(JFrame.EXIT_ON_CLOSE);
        setLayout(new BorderLayout(10, 10));

        // --- En-tête : Informations de fichier et temps d'exécution ---
        JPanel headerPanel = new JPanel(new GridLayout(2, 1));
        fileLabel = new JLabel("Fichier importé : Aucun", JLabel.LEFT);
        execTimeLabel = new JLabel("Temps d'exécution : 0 ms", JLabel.LEFT);
        headerPanel.add(fileLabel);
        headerPanel.add(execTimeLabel);

        // --- Panneau Latéral : Configuration des paramètres ---
        JPanel paramPanel = new JPanel(new GridLayout(0, 2, 5, 5));
        paramPanel.setBorder(BorderFactory.createTitledBorder("Paramètres Algorithme"));
        
        verticesField = new JTextField("30");
        colorsField = new JTextField("4");
        edgesField = new JTextField("100");
        popSizeField = new JTextField("100");
        crossoverSlider = new JSlider(0, 100, 85);
        mutationSlider = new JSlider(0, 100, 5);
        generationSlider = new JSlider(100, 5000, 1000);

        JLabel crossoverLabel = new JLabel("Taux crossover (%): 85%");
        JLabel mutationLabel = new JLabel("Taux mutation (%): 5%");
        JLabel generationLabel = new JLabel("Max générations: 1000");

        crossoverSlider.addChangeListener(e -> crossoverLabel.setText("Taux crossover (%): " + crossoverSlider.getValue() + "%"));
        mutationSlider.addChangeListener(e -> mutationLabel.setText("Taux mutation (%): " + mutationSlider.getValue() + "%"));
        generationSlider.addChangeListener(e -> generationLabel.setText("Max générations: " + generationSlider.getValue()));

        paramPanel.add(new JLabel("Nombre de sommets:"));
        paramPanel.add(verticesField);
        paramPanel.add(new JLabel("Nombre de couleurs:"));
        paramPanel.add(colorsField);
        paramPanel.add(new JLabel("Nombre maximal d'arêtes:"));
        paramPanel.add(edgesField);
        paramPanel.add(new JLabel("Taille population:"));
        paramPanel.add(popSizeField);
        paramPanel.add(crossoverLabel);
        paramPanel.add(crossoverSlider);
        paramPanel.add(mutationLabel);
        paramPanel.add(mutationSlider);
        paramPanel.add(generationLabel);
        paramPanel.add(generationSlider);

        // --- Panneau Central : Boutons d'actions ---
        JPanel buttonPanel = new JPanel();
        importButton = new JButton("Importer Graphe");
        runButton = new JButton("Lancer Algorithme");
        showGraphButton = new JButton("Afficher Graphe");
        saveButton = new JButton("Sauvegarder Solution");
        loadButton = new JButton("Charger Solution");
        verifyButton = new JButton("Vérifier B-Coloring");
        
        buttonPanel.add(importButton);
        buttonPanel.add(runButton);
        buttonPanel.add(showGraphButton);
        buttonPanel.add(saveButton);
        buttonPanel.add(loadButton);
        buttonPanel.add(verifyButton);

        // --- Zone Basse : Console de résultats textuels ---
        resultArea = new JTextArea(15, 60);
        resultArea.setEditable(false);
        resultArea.setFont(new Font("Monospaced", Font.PLAIN, 12));
        JScrollPane scroll = new JScrollPane(resultArea);
        scroll.setBorder(BorderFactory.createTitledBorder("Résultats en temps réel (Vecteurs inclus)"));

        // Panel de dessin du graphe
        graphPanel = new BColoringApp();

        // Assemblage de l'interface principale
        add(headerPanel, BorderLayout.NORTH);
        add(paramPanel, BorderLayout.WEST);
        add(buttonPanel, BorderLayout.CENTER);
        add(scroll, BorderLayout.SOUTH);

        // Configuration des événements des boutons
        setupEventHandlers();

        pack();
        setLocationRelativeTo(null);
    }

    /**
     * Initialise l'ensemble des écouteurs d'événements pour l'IHM.
     */
    private void setupEventHandlers() {
        
        // Action : Importer un graphe au format DIMACS
        importButton.addActionListener(e -> {
            JFileChooser chooser = new JFileChooser();
            if (chooser.showOpenDialog(this) == JFileChooser.APPROVE_OPTION) {
                File file = chooser.getSelectedFile();
                try {
                    try (Stream<String> lines = Files.lines(file.toPath())) {
                        lines.filter(line -> line.trim().startsWith("p "))
                             .findFirst()
                             .ifPresent(line -> {
                                 String[] tokens = line.trim().split("\\s+");
                                 if (tokens.length >= 4) {
                                     verticesField.setText(tokens[2]); 
                                     edgesField.setText(tokens[3]);   
                                 }
                             });
                    }

                    int n = Integer.parseInt(verticesField.getText());
                    int degreMax = 0;

                    // Réinitialisation de la mémoire graphique
                    BColoringApp.reinitialiserMatrice();
                    BColoringApp.setActualVerticesToDraw(n);

                    // Chargement des données DIMACS
                    GraphLoader.loadFromDIMACS(file, BColoringApp.getAdjMatrix(), n);

                    fileLabel.setText("Fichier importé : " + file.getName());
                    resultArea.setText(" Graphe importé avec succès.\n");

                    // Traitement statistique du degré max du graphe
                    for (int i = 0; i < n; i++) {
                        int d = GraphLoader.getDegre(i, BColoringApp.getAdjMatrix(), n);
                        if (d > degreMax) {
                            degreMax = d;
                        }
                    }
                    BColoringApp.setMaxDegree(degreMax);

                } catch (Exception ex) {
                    JOptionPane.showMessageDialog(this, "Erreur lors de la lecture du format DIMACS.", "Erreur", JOptionPane.ERROR_MESSAGE);
                }
            }
        });

        // Action : Lancer l'Algorithme Génétique sur un thread secondaire
        runButton.addActionListener(e -> {
            try {
                int n = Integer.parseInt(verticesField.getText());
                int k = Integer.parseInt(colorsField.getText());
                int pop = Integer.parseInt(popSizeField.getText());
                double cross = crossoverSlider.getValue() / 100.0;
                double mut = mutationSlider.getValue() / 100.0;
                int maxGen = generationSlider.getValue();

                ga = new GeneticAlgorithm(n, k, pop, cross, mut, maxGen, BColoringApp.getAdjMatrix(), graphPanel);
                resultArea.append("\n Début de l'exécution de la métaheuristique...\n");
                
                // Lancement en tâche de fond pour conserver la fluidité de l'interface graphique
                new Thread(() -> {
                    long startTime = System.currentTimeMillis();
                    ga.runAlgorithmWithUI(resultArea);
                    long endTime = System.currentTimeMillis();
                    
                    // Mise à jour sécurisée sur le thread d'événements de Swing
                    SwingUtilities.invokeLater(() -> execTimeLabel.setText("Temps d'exécution : " + (endTime - startTime) + " ms"));
                }).start();
                
            } catch (NumberFormatException ex) {
                JOptionPane.showMessageDialog(this, "Veuillez vérifier le format des paramètres numériques.", "Erreur", JOptionPane.ERROR_MESSAGE);
            }
        });

        // Action : Ouvrir la fenêtre du Graphe Visuel
        showGraphButton.addActionListener(e -> {
            JFrame graphFrame = new JFrame("Visualisation du Graphe B-Coloring");
            graphFrame.setSize(800, 700);
            graphFrame.add(graphPanel);
            graphFrame.setLocationRelativeTo(this);
            graphFrame.setVisible(true);
        });

        // Action : Vérifier la conformité stricte du B-Coloring (Nouvelle méthode connectée)
        verifyButton.addActionListener(e -> {
            if (ga == null || BColoringApp.getBestSolution() == null) {
                JOptionPane.showMessageDialog(this, 
                    "Veuillez d'abord importer un graphe et lancer l'algorithme pour obtenir une solution à vérifier.", 
                    "Aucune solution", 
                    JOptionPane.WARNING_MESSAGE);
                return;
            }
            
            resultArea.append("\n Analyse des contraintes du graphe en cours...\n");
            
            // Exécution du diagnostic complet
            String rapportDiagnostic = ga.verifierContraintesBColoring(BColoringApp.getBestSolution());
            
            // Affichage du rapport dans la console textuelle
            resultArea.append(rapportDiagnostic);
        });

        // --- Actions de persistance génériques ---
        saveButton.addActionListener(e -> resultArea.append("Fonctionnalité de sauvegarde appelée.\n"));
        loadButton.addActionListener(e -> resultArea.append("Fonctionnalité de chargement appelée.\n"));
    }

    // --- Point d'entrée de l'application ---
    public static void main(String[] args) {
        SwingUtilities.invokeLater(() -> {
            GeneticUI ui = new GeneticUI();
            ui.setVisible(true);
        });
    }
}
