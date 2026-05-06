<script setup lang="ts">
import { ref, onMounted} from 'vue'
import axios from 'axios'
import { useRoute, useRouter } from "vue-router"

const route = useRoute()
const router = useRouter()
const newName = ref('')
const isZoomed = ref(false)

// Liste des images
const images = ref<any[]>([])
const selectedId = ref<number | null>(Number(route.query.id) || null)

// Zoom

function toggleZoom() {
  isZoomed.value = !isZoomed.value
}

// Liste des mots-clés
const allKeywords = ref<string[]>([])
const selectedKeywordFromList = ref('')

// Données de l'image sélectionnée
const image = ref<any>(null)

// Champs pour ajouter / supprimer un mot-clé
const newKeyword = ref('')
const selectedKeyword = ref('')

// Similarité
const similarImages = ref<any[]>([])
const k = ref(5) // Nombre d'images similaires à afficher (valeur initiale à 5)
const descriptor = ref("gradient") // Valeur par défaut

// Charger la liste des images
async function loadImages() {
  try {
    const res = await axios.get('/images')
    images.value = res.data
  } catch (err) {
    console.error("Erreur chargement images :", err)
  }
}

// Charger les métadonnées d'une image
async function loadImageMetadata() {
  if (!selectedId.value) return
  try {
    const res = await axios.get(`/images/${selectedId.value}/metadata`)
    image.value = res.data
    newName.value = res.data.Name
  } catch (err) {
    console.error("Erreur chargement metadata :", err)
  }
}

// Charger les images similaires
async function loadSimilarImages() {
  if (!selectedId.value) return

  try {
    const res = await axios.get(`/images/${selectedId.value}/similar`, {
      params: {
        number: k.value,
        descriptor: descriptor.value
      }
    })
    similarImages.value = res.data
  } catch (err) {
    console.error("Erreur chargement images similaires :", err)
  }
}

// Télécharger l'image
function downloadImage() {
  if (!selectedId.value) return

  window.open(`/images/${selectedId.value}/download`, "_blank")
}

// Supprimer l'image
async function deleteImage() {
  if (!selectedId.value) return

  try {
    await axios.delete(`/images/${selectedId.value}`)
    alert("Image supprimée avec succès !")

    // Reset de l'affichage
    image.value = null
    selectedId.value = null

    await loadImages()
  } catch (err) {
    console.error("Erreur suppression :", err)
  }
}

// Ajouter un mot-clé
async function addKeyword() {
  const keyword = newKeyword.value || selectedKeywordFromList.value // Mot-clé saisit ou sélectionné
  if (!keyword || !selectedId.value) return

  await axios.put(`/images/${selectedId.value}/keywords?tag=${keyword}`) // Ajout du mot-clé à l'image
  alert("Mot-clé ajouté avec succès !")

  newKeyword.value = ''
  selectedKeywordFromList.value = ''

  // Mise à jour des métadonées de l'image et de la liste globale des mots-clés
  await loadImageMetadata()
  await loadAllKeywords()
}

// Supprimer un mot-clé
async function deleteKeyword() {
  if (!selectedKeyword.value || !selectedId.value) return
  await axios.delete(`/images/${selectedId.value}/keywords?tag=${selectedKeyword.value}`)
  alert("Mot-clé supprimé avec succès !")
  selectedKeyword.value = ''

  // Mise à jour des métadonées de l'image
  await loadImageMetadata()
}

// Charger tous les mots-clés
async function loadAllKeywords() {
  try {
    const res = await axios.get('/images/keywords')
    allKeywords.value = res.data
  } catch (err) {
    console.error("Erreur chargement keywords :", err)
  }
}

// Mise à jour de l'URL en fonction de l'id
function onSelectImage() {
  if (!selectedId.value) return

  // Met à jour l’URL
  router.push({ path: "/image", query: { id: selectedId.value } })

  // Recharge les métadonnées
  loadImageMetadata()

  // Recharge les mots-clés
  loadAllKeywords()

  // Réinitialise les images similaires
  similarImages.value = []
}

// Renommer le nom d'une image 
async function renameImage() {
  if (!selectedId.value) return

  const trimmedName = newName.value.trim()

  if (!trimmedName) {
    alert("Nom invalide")
    return
  }

  try {
    await axios.put(`/images/${selectedId.value}/rename`, null, {
      params: { name: trimmedName }
    })

    alert("Image renommée avec succès !")

    await loadImages()
    await loadImageMetadata()

    // remettre l’URL à jour si besoin
    router.push({ path: "/image", query: { id: selectedId.value } })

    newName.value = ''
  } catch (err: any) {
    if (err.response?.status === 400) {
      alert("Nom invalide")
    } else if (err.response?.status === 404) {
      alert("Image inexistante")
    } else {
      console.error("Erreur renommage :", err)
      alert("Erreur lors du renommage")
    }
  }
}

// Image précédente (id-1)
function goToNextImage() {
  if (!selectedId.value || images.value.length === 0) return

  const index = images.value.findIndex(img => img.id === selectedId.value)
  if (index === -1) return

  const nextIndex = (index + 1) % images.value.length
  selectedId.value = images.value[nextIndex].id

  onSelectImage()
}

// Image précédente (id+1)
function goToPreviousImage() {
  if (!selectedId.value || images.value.length === 0) return

  const index = images.value.findIndex(img => img.id === selectedId.value)
  if (index === -1) return

  const prevIndex = (index - 1 + images.value.length) % images.value.length
  selectedId.value = images.value[prevIndex].id

  onSelectImage()
}


// Charger toutes les images et tous les mots-clés
onMounted(() => {
  loadImages()
  loadAllKeywords()
  if (selectedId.value) {
    loadImageMetadata()
  }
})
</script>

<template>
  <div class="image-details">

    <!-- Sélection d'une image -->
    <div class="choice">
        <h2>Choisir une image</h2>
        <select v-model="selectedId" @change="onSelectImage">
        <option disabled value="">-- Choisir une image --</option>
        <option v-for="img in images" :key="img.id" :value="img.id">
            {{ img.name }}
        </option>
        </select>
    </div>

    <div v-if="image" class="content">
      <h2>{{ image.Name }}</h2>

      <div class="rename">
        <h3>Renommer l'image</h3>
        <input
          v-model="newName"
          type="text"
          placeholder="Nouveau nom"
        />
        <button @click="renameImage">Renommer</button>
      </div>

      <!-- Image précedente ou suivante -->
      <div class="nav-buttons">
        <button @click="goToPreviousImage" class="nav-btn">
          <i class="fa-solid fa-chevron-left"></i>
        </button>

        <button @click="goToNextImage" class="nav-btn">
          <i class="fa-solid fa-chevron-right"></i>
        </button>
      </div>
      
      <!-- Affichage de l'image sélectionnée -->
      <img :src="`/images/${selectedId}`" class="zoomable preview" :class="{ zoomed: isZoomed }" @click="toggleZoom" :alt="image.Name" />
      <p style="font-style: italic; margin-block: 0;">Clic gauche pour agrandir puis réduire</p>

      <!-- Télécharger ou supprimer l'image sélectionnée -->
      <div class="download-suppr">
        <button class="download-btn" @click="downloadImage">
          <i class="fa-solid fa-download"></i>
        </button>

        <button class="suppr-btn" @click="deleteImage">
          <i class="fa-solid fa-trash"></i>
        </button>
      </div>

      <!-- Affichage des images similaires -->
      <div class="similar">
        <h3>Images similaires</h3>

          <div>
            <label>Nombre :</label>
            <input type="number" v-model="k" min="1" />
          </div>

          <div>
            <label>Descripteur :</label>
            <select v-model="descriptor">
              <option value="gradient">Gradient</option>
              <option value="huesat">Hue/Saturation</option>
              <option value="rgb">RGB</option>
            </select>
          </div>

          <button @click="loadSimilarImages">Afficher</button>

        <div v-if="similarImages.length > 0" class="similar-grid">
          <div v-for="sim in similarImages" :key="sim.id" class="similar-card">
            <img :src="`/images/${sim.id}`" />
            <p>Score : {{ sim.score.toFixed(3) }}</p>
          </div>
        </div>
      </div>
     
      <!-- Liste des mots-clés -->
      <div class="keywords">
            <h3>Keywords :</h3>
            <ul>
                <li v-for="kw in image.Keywords" :key="kw">{{ kw }}</li>
            </ul>
      </div>
      

      <div class="inline">
        
        <!-- Ajouter un mot-clé -->
        <div class="section">
          <h3>Ajouter un mot-clé</h3>

          <!-- Saisie libre -->
          <!-- Si on tape quelque chose, on efface la sélection du menu déroulant -->

          <!-- Permet de valider avec Entrée -->
          <form @submit.prevent="addKeyword">
            <input
              v-model="newKeyword"
              placeholder="nouveau mot-clé"
              @input="selectedKeywordFromList = ''"
            />

          </form>

          <!-- Sélection depuis la liste des mots-clés existants -->
          <!-- Si on choisit un mot‑clé existant, on efface la saisie -->
          <select
            v-model="selectedKeywordFromList"
            @change="newKeyword = ''"
          >
            <option disabled value="">-- choisir un mot-clé existant --</option>
            <option v-for="kw in allKeywords" :key="kw" :value="kw">
              {{ kw }}
            </option>
          </select>

          <button @click="addKeyword">Ajouter</button>
        </div>

        <!-- Supprimer un mot-clé -->
        <div class="section">
            <h3>Supprimer un mot-clé</h3>
            <select v-model="selectedKeyword">
            <option disabled value="">-- choisir un mot-clé --</option>
            <option v-for="kw in image.Keywords" :key="kw" :value="kw">
                {{ kw }}
            </option>
            </select>
            <button @click="deleteKeyword">Supprimer</button>
        </div>
      </div>
    </div>
  </div>
</template>

<style>
.image-details {
  background-color: var(--brown);
  border-radius: var(--border-radius);
  padding: var(--padding);
  margin: var(--margin);
}

body {
  background-color: var(--brown);
  background-image: none;
}

nav {
  background-color: var(--brown-50);
}

.choice {
    display: inline-block;
    background-color: var(--blue);
    border-radius: var(--border-radius);
    padding: var(--padding);
}

.choice h2 {
    color: var(--yellow);
    margin: 0px 15px 15px 15px;
    font-size: 25px;
}

.similar h3, .section h3, .delete h3 {
  font-size: 20px;
  color: var(--yellow);
}

.keywords h3 {
    margin: 20px;
}

h3 {
  color: var(--yellow);
}

ul {
    display: block;
    justify-content: center;
    flex-wrap: wrap;
    gap: 10px;
    padding: 0;
    list-style: none;
}

li {
    display: inline-block;
    margin: var(--margin);
    color: var(--yellow);
}

.content h2 {
  font-size: 40px;
  text-shadow:
  -0px -0px 0 var(--blue),
    0px -0px 0 var(--blue),
  -0px 0px 0 var(--blue),
    3px  3px 2px var(--blue);
}

h2, label {
  color: var(--yellow);
}

.inline {
  display: flex;
  gap: 20px;
  justify-content: center;
}

.section {
    display: flex;
    flex-direction: column;
    align-items: center;
    background-color: var(--blue);
    border-radius:  var(--border-radius);
    padding-inline: var(--padding);
}

.similar {
    display: inline-block;
    background-color: var(--blue);
    border-radius:  var(--border-radius);
    padding-inline: var(--padding);
} 

.similar-grid {
  display: flex;
  flex-wrap: wrap;
  gap: 5px;
  margin-top: var(--margin);
}

.similar-card {
  width: 180px;
  display: flex;
  flex-direction: column;
  align-items: center;
  padding: 0;
}

.similar-card img {
  width: 90%;
  height: 100px;
  object-fit: cover;
  object-position: center;
  transition: transform 0.2s ease;
  padding: 0;
}

.similar-card img:hover {
  transform: scale(0.95);
}

.similar-card p {
  margin-top: 6px;
  font-size: 14px;
  color: var(--brown);
}

.card a {
  display: block;
  width: 100%;
}

button {
    margin: var(--margin);
    padding: 7px 10px 10px 10px;
    background-color: var(--yellow);
    border: 2px solid var(--brown);
    color:var(--brown);
}

.delete {
  display: inline-block;
  margin: var(--margin);
  background-color: var(--blue);
  border-radius:  var(--border-radius);
  padding-inline: var(--padding);
}

.preview img {
  width: 20vw;
}

.download-btn, .suppr-btn, .nav-btn {
  margin: var(--margin);
  background-color: var(--yellow);
  color: var(--brown);
  border: 2px solid var(--brown);
  border-radius: 30px;
  font-size: 18px;
}

.download-btn {
  padding: 9px 12px;
}

.suppr-btn {
  padding: 9px 13px;
}

.nav-btn {
  padding: 9px 15px;
}

.download-btn i, .suppr-btn i {
  pointer-events: none;
}

.zoomable {
  transition: transform 0.2s ease;
  cursor: pointer;
}

.zoomed {
  transform: scale(2);
}

</style>
