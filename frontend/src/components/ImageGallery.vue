<script setup lang="ts">
import { ref, onMounted } from 'vue'
import { fetchImages, type Image } from '../http-api'
import axios from 'axios'

// Liste des images
const images = ref<Image[]>([])

// Variables de tri
const sortField = ref<'id' | 'name' | 'keywords'>('name')
const sortOrder = ref<'asc' | 'desc'>('asc')

const stats = ref({
  totalImages: 0,
  jpgCount: 0,
  pngCount: 0,
  totalKeywords: 0
})

// Charger la liste des images
async function loadImages() {
  const baseImages = await fetchImages()

  for (const img of baseImages) {
    const meta = await axios.get(`/images/${img.id}/metadata`)
    img.Keywords = meta.data.Keywords
  }

  images.value = baseImages
  sortImages()
}

// Télécharger l'image
function downloadImage(id: number) {
  window.open(`/images/${id}/download`, "_blank")
}

// Supprimer l'image
async function deleteImage(id: number) {
  const confirmed = window.confirm(
    "Voulez-vous vraiment supprimer cette image ?"
  )

  if (!confirmed) return

  try {
    await axios.delete(`/images/${id}`)
    alert("Image supprimée avec succès !")

    await loadImages() // recharge la galerie
  } catch (err) {
    console.error("Erreur suppression :", err)
    alert("Erreur lors de la suppression de l'image.")
  }
}

// Filtrer les images par keywords dans la galerie
async function filterByKeyword(keyword: string) {
  try {
    const response = await axios.get('/images/search', {
      params: { keywords: keyword }
    })

    const filteredImages = response.data
    const enrichedImages = []

    for (const img of filteredImages) {
      const meta = await axios.get(`/images/${img}/metadata`)
      enrichedImages.push({
        id: img,
        name: meta.data.Name,
        Keywords: meta.data.Keywords
      })
    }

    images.value = enrichedImages
    sortImages()

  } catch (err: any) {
    if (err.response?.status === 404) {
      alert(`Aucune image trouvée pour le mot-clé : ${keyword}`)
      images.value = []
    } else {
      console.error("Erreur filtrage par mot-clé :", err)
    }
  }
}

// Supprimer toutes les images
async function deleteAllImages() {
  const confirmed = window.confirm(
    "Êtes-vous sûr de vouloir supprimer toutes les images ? Cette action est irréversible."
  )

  if (!confirmed) return

  try {
    await axios.delete('/images')
    alert("Toutes les images ont été supprimées avec succès !")

    await loadImages()
  } catch (err) {
    console.error("Erreur suppression globale :", err)
    alert("Erreur lors de la suppression de toutes les images.")
  }
}

// Afficher une image aléatoire
function goToRandomImage() {
  if (!images.value || images.value.length === 0) {
    alert("Aucune image disponible.");
    return;
  }

  const randomIndex = Math.floor(Math.random() * images.value.length);
  const randomImage = images.value[randomIndex];

  if (!randomImage) return;

  window.location.href = `/image?id=${randomImage.id}`;
}

// Tri
function sortImages() {
  images.value.sort((a, b) => {
    let valA: any
    let valB: any

    switch (sortField.value) {
      case 'id':
        valA = a.id
        valB = b.id
        break

      case 'name':
        valA = a.name.toLowerCase()
        valB = b.name.toLowerCase()
        break

      case 'keywords':
        valA = a.Keywords?.length || 0
        valB = b.Keywords?.length || 0
        break
    }

    if (sortOrder.value === 'asc') return valA > valB ? 1 : -1
    return valA < valB ? 1 : -1
  })
}

async function loadStats() {
  try {
    const response = await axios.get('/images/stats')
    stats.value = response.data
  } catch (err) {
    console.error("Erreur chargement stats :", err)
  }
}

onMounted(async () => {
  await loadImages()
  await loadStats()
  const cards = document.querySelectorAll('.card')

  const observer = new IntersectionObserver(
    entries => {
      entries.forEach(entry => {
        if (entry.isIntersecting) {
          entry.target.classList.add('visible')
        }
      })
    },
    { threshold: 0.2 } // 20% visible = déclenchement
  )

  cards.forEach(card => observer.observe(card))
})
</script>

<template>
  <div class="gallery">
    <h2>Galerie d'images :</h2>

    <div class="stats-bar">
      <div class="stat-item">
        <span class="stat-label">Total :</span>
        <span class="stat-value">{{ stats.totalImages }}</span>
      </div>
      <div class="stat-item">
        <span class="stat-label">Formats :</span>
        <span class="stat-value">{{ stats.jpgCount }} JPG / {{ stats.pngCount }} PNG</span>
      </div>
      <div class="stat-item">
        <span class="stat-label">Mots-clés :</span>
        <span class="stat-value">{{ stats.totalKeywords }} différent(s)</span>
      </div>
    </div>

    <div class="delete-random">
      <div class="delete-all">
            <!-- Supprimer toutes les images -->
            <p>Supprimer toutes les images</p>

            <button class="suppr-btn" @click="deleteAllImages">
              <i class="fa-solid fa-trash"></i>
            </button>
          </div>

          <!-- Image aléatoire -->
          <div class="random-img">
            <p>Image aléatoire</p>
            <button class="random-btn" @click="goToRandomImage">
              <i class="fa-solid fa-shuffle"></i>
            </button>
          </div>
    </div>
    

    <div v-if="images.length === 0">Aucune image disponible.</div>

    <!-- Tri des images -->  
    <div class="sort">
      <label>Trier par:</label>

      <select v-model="sortField" @change="sortImages">
        <option value="name">Nom</option>
        <option value="id">ID</option>
        <option value="keywords">Nombre de keywords</option>
      </select>

      <select v-model="sortOrder" @change="sortImages">
        <option value="asc">Croissant</option>
        <option value="desc">Décroissant</option>
      </select>
    </div>

    <div class="grid">
      <div class="card" v-for="img in images" :key="img.id">
        <!-- Aperçu de l'image et lien vers sa page -->
        <router-link :to="`/image?id=${img.id}`">
          <img :src="`/images/${img.id}`" :alt="img.name" />
        </router-link>

        <!-- Nom de l'image -->
        <p>{{ img.name }}</p>

        <!-- Liste des keywords de l'image -->
        <ul>
          <li v-for="kw in img.Keywords" :key="kw" @click="filterByKeyword(kw)" class="keyword"> {{ kw }} </li>
        </ul>
        
        <!-- Télécharger l'image -->
        <button class="download-btn" @click="downloadImage(img.id)">
          <i class="fa-solid fa-download"></i>
        </button>

        <!-- Supprimer l'image -->
        <button class="suppr-btn" @click="deleteImage(img.id)">
          <i class="fa-solid fa-trash"></i>
        </button>

      </div>

    </div>
  </div>
</template>

<style>

body {
  background-color: var(--brown);
  background-image: none;
}

nav {
  background-color: var(--brown-50);
}

.gallery {
  margin-top: 20px;
}

.grid {
  display: grid;
  grid-template-columns: repeat(auto-fill, minmax(180px, 1fr));
  gap: 15px;
}

.card {
  padding: 10px;
  border-radius: 8px;
  text-align: center;
  background-color: var(--blue);
  color: var(--brown);
  opacity: 0;
  transform: translateY(20px);
  transition: opacity 0.4s ease, transform 0.4s ease;
}

.card.visible {
  opacity: 1;
  transform: translateY(0);
}

.card img {
  width: 100%;
  height: 100px;
  object-fit: cover;
  border-radius: 4px;
  transition: transform 0.2s ease;
}

.card img:hover {
  transform: scale(0.95);
}

.card ul {
  padding: 0;
  list-style: none;
  margin-top: 10px;
}

.card a {
  display: block;
  width: 100%;
}

.card p {
  color: var(--yellow);
  font-size: 20px;
}

h2 {
  color: var(--yellow);
}

p {
  color: var(--brown);
  font-weight: bold;
}

.download-btn, .suppr-btn, .random-btn {
  margin: var(--margin);
  padding: 9px 12px;
  background-color: var(--yellow);
  color: var(--brown);
  border: 2px solid var(--brown);
  border-radius: 30px;
  font-size: 18px;
  text-decoration: none;
}

.download-btn i {
  pointer-events: none;
}

.keyword {
  cursor: pointer;
  text-decoration: underline;
  color: var(--yellow);
  font-weight: bold;
}

.delete-random {
  display: inline-flex;
}

.delete-random p {
  color: var(--yellow);
}

.delete-all, .random-img {
  display: flex;
}

.sort {
  margin: var(--margin);
}

.sort label {
  color: var(--yellow);
  font-weight: bold;
  margin-right: 5px;
}

.sort select {
  margin-inline: 5px;
  font-size: 14px;
}

.stats-bar {
  display: flex;
  gap: 20px;
  background-color: var(--blue);
  padding: 15px;
  border-radius: 12px;
  margin-bottom: 20px;
  border: 1px solid var(--yellow);
  justify-content: center;
}

.stat-item {
  font-family: sans-serif;
}

.stat-label {
  color: var(--yellow);
  font-weight: bold;
  margin-right: 8px;
}

.stat-value {
  color: var(--yellow); 
  font-weight: normal;
}
</style>