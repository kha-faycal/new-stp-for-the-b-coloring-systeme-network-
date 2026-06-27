import random

def generer_graphe_dimacs(nom_fichier, nb_sommets, probabilite):
    arêtes = []
    
    # Génération des connexions aléatoires entre les 100 sommets
    for i in range(1, nb_sommets + 1):
        for j in range(i + 1, nb_sommets + 1):
            if random.random() < probabilite:
                arêtes.append((i, j))
                
    # Écriture au format DIMACS standard (.col)
    with open(nom_fichier, 'w') as f:
        f.write(f"c Fichier de test pour b-coloration - 100 sommets\n")
        f.write(f"c Genere aleatoirement avec une probabilite de {probabilite}\n")
        f.write(f"p edge {nb_sommets} {len(arêtes)}\n")
        
        for u, v in arêtes:
            f.write(f"e {u} {v}\n")
            
    print(f"✔ Graphe généré avec succès : {nom_fichier} ({len(arêtes)} arêtes trouvées).")

# Lancement pour 100 sommets et 15% de densité
generer_graphe_dimacs("graphe_100-0.5.col", 100, 0.5)
