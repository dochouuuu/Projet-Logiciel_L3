<script setup lang="ts">
import { ref, onMounted, onUnmounted } from 'vue'
import type { Image } from '../http-api'
import axios from 'axios'

const images = ref<Image[]>([])

const isAltBackground = ref(false)

// Changer le background
function changeBackground() {
  isAltBackground.value = !isAltBackground.value

  const newBg = isAltBackground.value ? "/mif2.JPG" : "/mif.JPG"
  document.body.style.backgroundImage = `url("${newBg}")`
}

// Charger la liste des images
async function loadImages() {
  try {
    const response = await axios.get('/images')
    if (response.status === 200) {
      images.value = response.data
    }
  } catch (error) {
    console.error('Erreur lors du chargement des images :', error)
  }
}

// Changer le background-image si on appuie sur la touche D du clavier
function onKeyDown(e: KeyboardEvent) {
  if (e.key.toLowerCase() === "d") {
    changeBackground()
  }
}

// Montage
onMounted(() => {
  loadImages()
  window.addEventListener("keydown", onKeyDown)
})

// Démontage
onUnmounted(() => {
  window.removeEventListener("keydown", onKeyDown)
})

</script>

<template>
  <div class="home">
   
  </div>
</template>

<style>
body {
  background: var(--brown);
  margin: 0;
  padding: 0;

  background-image: url("/mif.JPG");
  background-size: cover;
  background-repeat: no-repeat;
  background-position: center;
  background-attachment: fixed;
}

nav {
  background-color: none;
}

p {
  color: var(--yellow);
}
</style>