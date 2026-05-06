<script setup lang="ts">
import { ref, onMounted} from 'vue'

// Choix du thème
const currentTheme = ref('default')

function setTheme(theme: string) {
  currentTheme.value = theme
  document.documentElement.className = `theme-${theme}`
}

function updateColor(variable: string, value: string) {
  document.documentElement.style.setProperty(variable, value)
}

function onColorChange(variable: string, event: Event) {
  const input = event.target as HTMLInputElement
  updateColor(variable, input.value)
}

onMounted(() => {
  // Au lancement on applique thème par défaut
  setTheme('default')
})
</script>

<template>  
  <header>
    <!-- Menu de navigation -->
        <nav>
          <ul>
            <li><router-link to="/home">Accueil</router-link></li>
            <li><router-link to="/gallery">Voir la galerie</router-link></li>
            <li><router-link to="/upload">Importer une image</router-link></li>
            <li><router-link to="/image">Sélectionner une image</router-link></li>
            <li><router-link to="/search">Rechercher une image</router-link></li>
            <li><router-link to="/game">Jeu de Similarité</router-link></li>
            <li><router-link to="/clickgame/start">ClickGame</router-link></li>
          </ul>
        </nav>
  </header>

  <!-- Suspense pour la gestion du chargement asynchrone des composants -->
  <Suspense>
    <div id="app">
      
    <h1>PDL - L3</h1>
      <h1>Bienvenue sur l'application d'images !</h1>
      <p>Groupe M1F</p>

      <!-- Choix du thème -->
      <div class="theme-buttons">
        <button @click="setTheme('default')">Thème par défaut</button>
        <button @click="setTheme('1')">Thème 1</button>
        <button @click="setTheme('2')">Thème 2</button>
      </div>

      <p> Définissez votre propre thème :</p>
      <div class="theme-buttons">
        <input type="color" @input="onColorChange('--blue', $event)">
        <input type="color" @input="onColorChange('--yellow', $event)">
        <input type="color" @input="onColorChange('--brown', $event)">
      </div>
      <!-- Affichage dynamique des vues selon la route -->
      <router-view />      
    </div>
  </Suspense>
</template>

<style>
:root {
  --blue: #c1dbe8;
  --yellow: #fff1b5;
  --brown: #43302e;
  --brown-50: color-mix(in srgb, var(--brown) 50%, transparent);
  --border-radius: 15px;
  --padding: 17px;
  --margin: 15px;
}

.theme-default {
  --blue: #fff1b5;
  --yellow: #43302e;
  --brown: #c1dbe8;
}

.theme-1 {
  --blue: #aeb185;
  --yellow: #818455;
  --brown: #ddd4c7;
}

.theme-2 {
  --blue: #b99099;
  --yellow: #654c52;
  --brown: #e8dddd;
}

body {
  background: var(--brown);
  background-color: var(--brown);
  background-image: none;
  
  margin: 0;
  padding: 0;
}

body::after {
  content: "";
  position: fixed;     
  top: 0;
  left: 0;
  width: 100vw;
  height: 100vh;

  background: var(--brown);
  opacity: 0.7;             
  pointer-events: none;    
  z-index: 0;              
}

img :first-of-type {
  max-width: 70%;
  max-height: 100%;
}

h1 {
  color: var(--yellow);
  margin-block: 5px;
}

header {
  position: fixed;
  top: 0;
  left: 0;
  width: 100%;
  background: var(--brown);

  z-index: 10;
  background: none;
}

nav {
  display: flex;
  justify-content: right;
  background-color: none;
}

nav ul {
  list-style-type: none;
  padding: 0;
  justify-content: right;
}

nav li {
  margin: var(--margin);
  padding: var(--padding);

  display: inline;
  gap: 20px;
}

#app {
  justify-content: center;
  align-self: center;
  z-index: 2;  
}

.theme-buttons {
  justify-content: center;
  align-content: center;
  display: flex;
}

.theme-buttons > button, .theme-buttons > input {
  margin: var(--margin);
  padding: 7px 10px 10px 10px;
  background-color: var(--yellow);
  border: 2px solid var(--brown);
  color:var(--brown);
}

p {
  color: var(--yellow);
  size:25px;
}

img {
  max-width: 50%;
}

a {
  color: var(--yellow);
}

a:link, a:visited {
  color: var(--yellow);
}

a:hover {
  color: #f4f0e1;
}

.theme-buttons p {
  color: var(--yellow);
  font-weight: bold;
}

.theme-buttons input  {
  border-radius: var(--border-radius);
}
</style>