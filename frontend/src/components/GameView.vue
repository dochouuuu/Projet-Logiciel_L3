<script setup lang="ts">
import { ref, onMounted } from 'vue'
import axios from 'axios'

interface GameData {
  target: number
  choices: number[]
  correct: number
}

const target = ref<number | null>(null)
const choices = ref<number[]>([])
const selected = ref<number | null>(null)
const correct = ref<number | null>(null)
const attempts = ref<number>(2) // 2 chances

// Charger une nouvelle partie
async function loadGame() {
  try {
    const { data } = await axios.get<GameData>('/images/game/similarity', {
      params: { descriptor: 'rgb' }
    })

    target.value = data.target
    choices.value = data.choices

    correct.value = data.correct
    selected.value = null
    attempts.value = 2
  } catch (error: any) {
    console.error('Erreur chargement jeu:', error)

    if (error.response) {
      alert(`Erreur backend : ${error.response.status} - ${error.response.statusText}`)
    } else if (error.request) {
      alert('Impossible de contacter le serveur.')
    } else {
      alert('Erreur inconnue : ' + error.message)
    }
  }
}

// URL d'une image
function getImageUrl(id: number | null) {
  return id !== null ? `/images/${id}/download` : ''
}

// Vérifier la réponse
function checkAnswer(id: number) {
  if (selected.value !== null) return

  // Si c'est la bonne réponse
  if (id === correct.value) {
    selected.value = id

    // Attendre une seconde puis lancer une nouvelle partie
    setTimeout(() => {
      nextRound()
    }, 500)

  } else {
    attempts.value--

    // Si plus de vie
    if (attempts.value <= 0) {
      selected.value = id

      // Attendre une seconde puis lancer une nouvelle partie
      setTimeout(() => {
        nextRound()
      }, 500)
    }
  }
}

// Nouvelle partie
function nextRound() {
  loadGame()
}

// Choix aléatoire
function randomChoice() {
  if (!choices.value.length) return
  const rand = choices.value[Math.floor(Math.random() * choices.value.length)]!
  checkAnswer(rand)
}

onMounted(loadGame)
</script>

<template>
  <h2>Jeu : Trouve l’image la plus similaire</h2>
  <div class="game">
    <div class="target">
      <h3>Image cible</h3>
      <div class="target-card" v-if="target">
        <img :src="getImageUrl(target)" alt="Image cible" />
      </div>
    </div>

    <p class="lives"> Vies : {{ attempts }}</p>

    <div class="game-grid">
      <img
        v-for="id in choices"
        :key="id"
        class="game-img"
        :class="{
          correct: selected !== null && id === correct,
          wrong: selected !== null && id === selected && id !== correct
        }"
        :src="getImageUrl(id)"
        @click="selected === null && checkAnswer(id)"
      />
    </div>

  <div class="game-buttons">
    <button @click="nextRound">Nouvelle partie</button>
    <button @click="randomChoice">Choix aléatoire</button>
  </div>
</div>

</template>

<style>
body {
  background-color: var(--brown);
  background-image: none;
}

.target-card img {
  width: 150px;
  height: 150px;
  object-fit: cover;
}

.game {
  display: inline-block;
  background-color: var(--blue);
  border-radius: var(--border-radius);
  padding-inline: var(--padding);
  padding-bottom: var(--padding);
  margin-top: var(--margin);
  color: var(--brown);
}

.game h3 {
  font-size: 20px;
  color: var(--yellow);
}

.target-card img {
  width: 180px;
  height: 180px;
  object-fit: cover;
  border-radius: var(--border-radius);
}

.game-grid {
  display: flex;
  flex-wrap: wrap;
  gap: 30px;
  justify-content: center;
  margin-top: var(--margin);
}

.game-img {
  width: 180px;
  aspect-ratio: 1 / 1; /* carré parfait */
  object-fit: cover;
  object-position: center;
  border-radius: var(--border-radius);
  cursor: pointer;
  transition: transform 0.2s ease, border-color 0.2s ease;
  border: 3px solid transparent;
}

.game-img:hover {
  transform: scale(0.95);
}

.game-img.correct {
  border-color: #4caf50;
}

.game-img.wrong {
  border-color: #f44336;
}

.lives {
  font-size: 1.2rem;
  font-weight: bold;
  color: #f44336;
  text-align: center;
}

.game-buttons {
  display: flex;
  justify-content: center;
  gap: 1rem;
  margin-top: var(--margin);
}

.lives {
  font-size: 1.2rem;
  font-weight: bold;
  color: #f44336;
}

button {
  
    margin: var(--margin);
    padding: 7px 10px 10px 10px;
    background-color: var(--yellow);
    border: 2px solid var(--brown);
    color:var(--brown);
}

</style>
