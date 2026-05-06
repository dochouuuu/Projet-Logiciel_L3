<script setup lang="ts">
import { ref, onMounted } from 'vue'
import { fetchImages, type Image } from '../http-api'  
import axios from 'axios'

const images = ref<Image[]>([])
const selectedId = ref<number | null>(null)

// Charger la liste des images
async function loadImages() {
  try {
    images.value = await fetchImages()   
  } catch (err) {
    console.error("Erreur chargement images :", err)
  }
}

// Supprimer un image
async function deleteImage() {
  if (!selectedId.value) return

  try {
    await axios.delete(`/images/${selectedId.value}`)
    alert("Image supprimée avec succès !")

    // Reset de l'affichage
    selectedId.value = null

    await loadImages()
  } catch (err) {
    console.error("Erreur suppression :", err)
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

    selectedId.value = null
    await loadImages()
  } catch (err) {
    console.error("Erreur suppression globale :", err)
    alert("Erreur lors de la suppression de toutes les images.")
  }
}

onMounted(loadImages)
</script>

<template>
  <div class="delete">
    <h2>Supprimer une image</h2>

    <select v-model="selectedId">
      <option disabled value="">-- Choisir une image --</option>
      <option v-for="img in images" :key="img.id" :value="img.id">
        {{ img.name }}
      </option>
    </select>

    <button @click="deleteImage" :disabled="!selectedId">
      Supprimer
    </button>
  </div>

  <div>
    <h2>Supprimer toutes les images</h2>
    
    <button @click="deleteAllImages" :disabled="images.length === 0">
      Supprimer toutes les images
    </button>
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

h2 {
  color: var(--yellow);
}

.delete {
  display: inline-block;
  margin: var(--margin);
  background-color: var(--blue);
  border-radius:  var(--border-radius);
  padding-inline: var(--padding);
  color: var(--brown);
}

.delete h2 {
  color: var(--brown);
}

button {
  display: block;
  margin-block: var(--margin);
  margin-inline: auto;
  padding: 7px 10px 10px 10px;
  background-color: var(--yellow);
  border: 2px solid var(--brown);
  color: var(--brown);
}

</style>