<script setup lang="ts">
import { ref } from 'vue'
import axios from 'axios'

const files = ref<File[]>([])

// Gestion de l’upload multiple
function handleFileUpload(event: Event) {
  const target = event.target as HTMLInputElement
  if (target.files) {
    files.value = Array.from(target.files)
  }
}

// Envoi des fichiers au serveur
async function submitFiles() {
  if (files.value.length === 0) {
    return alert('Veuillez sélectionner au moins un fichier !')
  }

  const formData = new FormData()

  // IMPORTANT : "files" doit matcher le backend
  files.value.forEach(file => {
    formData.append('files', file)
  })

  try {
    await axios.post('/images/multiple', formData, {
      headers: {
        'Content-Type': 'multipart/form-data'
      }
    })

    alert('Upload multiple réussi !')
    files.value = []

  } catch (error: any) {
    console.error('Erreur upload multiple :', error)

    if (error.response?.status === 415) {
      alert('Certains fichiers ne sont pas supportés')
    } else {
      alert('Erreur lors de l’upload')
    }
  }
}

</script>

<template>
  <div class="upload">
    <h2>Importer plusieurs images :</h2>

    <!-- IMPORTANT : multiple -->
    <input type="file" multiple @change="handleFileUpload" />

    <p v-if="files.length > 0">
      {{ files.length }} fichier(s) sélectionné(s)
    </p>
    
    <button @click="submitFiles">
      Upload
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

.upload {
  display: inline-flex;
  flex-direction: column;
  align-items: center;

  margin: var(--margin);
  background-color: var(--blue);
  border-radius:  var(--border-radius);
  padding-inline: var(--padding);
  color: var(--brown);
}

.upload > h2, input {
  color: var(--brown);
}

button {
  display: block;
  margin: var(--margin);
  padding: 7px 10px 10px 10px;
  background-color: var(--yellow);
  border: 2px solid var(--brown);
  color: var(--brown);
}

input {
  display: block;
  background-color: var(--blue);
  margin: var(--margin);
  padding: var(--padding);
  margin: var(--margin);
  border-radius: var(--border-radius);
  color: var(--brown);
}

</style>
