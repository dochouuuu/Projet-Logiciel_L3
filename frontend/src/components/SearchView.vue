<script setup lang="ts">
import { onMounted, ref } from "vue"
import axios from "axios"

// Champs de recherche
const name = ref("")
const maxWidth = ref(0)
const selectedSize = ref("all")
const type = ref("all")
const keywordInput = ref("")

const images = ref<{ id: number, name: string, Keywords: string[] }[]>([])

onMounted(async () => {
  const res = await fetch('/images/stats')
  const data = await res.json()
  maxWidth.value = data.maxWidth
})

// On définit 3 paliers dynamiques
const getThresholds = () => {
  // On vérifie si maxWidth existe et est bien un nombre
  if (!maxWidth.value || isNaN(maxWidth.value)) {
    return { small: 0, medium: 0 }
  }

  return {
    small: Math.round(maxWidth.value * 0.33),
    medium: Math.round(maxWidth.value * 0.66)
  }
}

// Fonction de recherche
async function searchImages() {
  // Préparation des paramètres de recherche
  const params = new URLSearchParams()

  if (name.value.trim()) params.append("name", name.value.trim())
  
  // Utilise selectedSize et envoie-le sous le nom "size"
  if (selectedSize.value !== "all") {
    params.append("size", selectedSize.value)
  }

  // Pour le type, on n'envoie rien si c'est "all"
  if (type.value !== "all") {
    params.append("type", type.value)
  }

  // Mots-clés (séparés par des virgules)
  if (keywordInput.value.trim()) {
    params.append("keywords", keywordInput.value.trim())
  }

  try {
    // Appel au backend pour récupérer les IDs correspondant à la recherche
    const response = await fetch(`/images/search?${params.toString()}`)

    if (response.ok) {
      // Le backend renvoie une liste d'IDs
      const ids: number[] = await response.json()

      // On prépare un tableau pour stocker les résultats complets
      const results = []

      // Pour chaque ID, on récupère les métadonnées (nom + mots-clés)
      for (const id of ids) {
        const meta = await axios.get(`/images/${id}/metadata`)

        // On construit un objet image complet comme dans la galerie
        results.push({
          id,
          name: meta.data.Name,
          Keywords: meta.data.Keywords
        })
      }

      // On met à jour la liste affichée
      images.value = results

    } else if (response.status === 404) {
      images.value = []
      alert("Aucune image trouvée.")
    } else {
      console.error("Erreur lors de la recherche:", response.status)
      images.value = []
    }
  } catch (err) {
    console.error("Erreur lors de la recherche :", err)
    images.value = []
  }
}

</script>

<template>
  <h2>Recherche d'images</h2>

  <!-- Permet de valider avec Entrée -->
  <form @submit.prevent="searchImages">

    <div class="form">
      <input v-model="name" placeholder="Nom" />

      <select v-model="selectedSize" class="select-type">
        <option value="all">Toutes les tailles</option>
        <option value="small">Petite (< {{ getThresholds().small }}px)</option>
        <option value="medium">Moyenne ({{ getThresholds().small }}px - {{ getThresholds().medium }}px)</option>
        <option value="large">Grande (> {{ getThresholds().medium }}px)</option>
      </select>

      <select v-model="type" class="select-type">
        <option value="all">Tous les formats</option>
        <option value="jpg">JPG / JPEG</option>
        <option value="png">PNG</option>
      </select>

      <input v-model="keywordInput" placeholder="Mot-clé (séparés par des virgules)" />
    </div>

    <button @click="searchImages">Rechercher</button>

  </form>

  <!-- Résultats sous forme de galerie -->
  <div class="grid" v-if="images.length > 0">
    <div class="card" v-for="img in images" :key="img.id">

      <router-link :to="`/image?id=${img.id}`">
        <img :src="`/images/${img.id}`" :alt="img.name" />
      </router-link>

      <p>{{ img.name }}</p>

      <ul>
        <li v-for="kw in img.Keywords" :key="kw">{{ kw }}</li>
      </ul>

    </div>
  </div>

  <p v-else>Aucune image trouvée.</p>
</template>

<style scoped>
body {
  background-color: var(--brown);
  background-image: none;
}

nav {
  background-color: var(--brown-50);
}

.form input{
  margin:5px;
  display: inline;
  background-color: var(--blue);
  padding: var(--padding);
  border-radius: var(--border-radius);
  color : var(--brown);
}

.results{
  display:flex;
  flex-wrap:wrap;
}

.image-card{
  margin:10px;
  border: 1px solid #ccc;
  padding: 10px;
  border-radius: 10px;
}

button {
  margin-block: var(--margin);
  margin-inline: auto;
  padding: 7px 10px 10px 10px;
  background-color: var(--yellow);
  border: 2px solid var(--brown);
  color:var(--brown);
}

div {
  display: block;
}

h2 {
  display: block;
  color: var(--yellow);
}

.grid {
  display: grid;
  grid-template-columns: repeat(auto-fill, minmax(150px, 1fr));
  gap: 15px;
  margin-top: 20px;
}

.card {
  border: 1px solid #ccc;
  padding: 10px;
  border-radius: 8px;
  text-align: center;
  background-color: var(--blue);
  color: var(--brown);
}

.card img {
  max-width: 100%;
  height: auto;
  border-radius: 4px;
}

.card ul {
  padding: 0;
  list-style: none;
  margin-top: 10px;
}

.card li {
  color: var(--brown);
  font-size: 0.9rem;
}

p {
  color: var(--brown);
  font-weight: bold;
}

.select-type {
  margin: 5px;
  display: inline;
  background-color: var(--blue);
  padding: var(--padding);
  border-radius: var(--border-radius);
  color: var(--brown);
  border: none; /* Pour enlever la bordure par défaut */
  cursor: pointer;
}

</style>