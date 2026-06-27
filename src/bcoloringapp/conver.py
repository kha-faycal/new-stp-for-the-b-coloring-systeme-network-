import tkinter as tk
from tkinter import filedialog

def mtx_to_dimacs(mtx_file, dimacs_file):
    edges = set()
    n = 0
    with open(mtx_file, 'r') as f:
        for line in f:
            if line.startswith('%'):
                continue
            parts = line.strip().split()
            # Première ligne utile : nb sommets, colonnes, arêtes
            if len(parts) == 3 and n == 0:
                n, _, _ = map(int, parts)
                continue
            if len(parts) >= 2:
                u, v = map(int, parts[:2])
                if u != v:  # éviter les boucles
                    edges.add(tuple(sorted((u, v))))
    m = len(edges)
    with open(dimacs_file, 'w') as out:
        out.write(f"p edge {n} {m}\n")
        for u, v in sorted(edges):
            out.write(f"e {u} {v}\n")

# Interface pour choisir le fichier
root = tk.Tk()
root.withdraw()  # cacher la fenêtre principale

print("Sélectionne ton fichier .mtx à convertir...")
mtx_path = filedialog.askopenfilename(
    title="Choisir un fichier MatrixMarket",
    filetypes=[("MatrixMarket files", "*.mtx"), ("All files", "*.*")]
)

if mtx_path:
    output_path = mtx_path.replace(".mtx", ".col")
    mtx_to_dimacs(mtx_path, output_path)
    print(f"Conversion terminée ! Fichier DIMACS créé : {output_path}")
else:
    print("Aucun fichier sélectionné.")
