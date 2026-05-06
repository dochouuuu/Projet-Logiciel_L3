<script setup lang="ts">
import { ref, onUnmounted } from 'vue'
import axios from 'axios'

const GAME_WIDTH = 800
const GAME_HEIGHT = 500
const IMG_SIZE = 120
const INITIAL_TIME = 15

const score = ref(0)
const remainingTime = ref(INITIAL_TIME)
const gameActive = ref(false)

const imgUrl = ref('')
const imgX = ref(0)
const imgY = ref(0)

let timerInterval: number | null = null

// Définir une position aléatoire
function randomPosition() {
  imgX.value = Math.floor(Math.random() * (GAME_WIDTH - IMG_SIZE))
  imgY.value = Math.floor(Math.random() * (GAME_HEIGHT - IMG_SIZE))
}

// Lnacer le jeu
async function startGame() {
  try {
    const res = await axios.post('/images/clickgame/start', null, { responseType: 'text' })
    imgUrl.value = `/images/${res.data}`

    score.value = 0
    remainingTime.value = INITIAL_TIME
    gameActive.value = true

    randomPosition()
    startTimer()

  } catch (err) {
    console.error("Erreur démarrage jeu :", err)
  }
}

// Chronomètre
function startTimer() {
  if (timerInterval) clearInterval(timerInterval)

  timerInterval = setInterval(async () => {
    try {
      const res = await axios.get('/images/clickgame/score', { responseType: 'text' })
      const text = res.data as string

      const match = text.match(/Score : (\d+), Temps restant : (\d+)s/)
      if (match) {
        score.value = Number(match[1])
        remainingTime.value = Number(match[2])
      }

      if (remainingTime.value <= 0) {
        stopGame()
      }

    } catch (err) {
      console.error("Erreur timer :", err)
    }
  }, 1000)
}

// Arrêter le jeu
function stopGame() {
  gameActive.value = false
  if (timerInterval) clearInterval(timerInterval)
  timerInterval = null
}

// Cliquer sur l'image
async function handleClick() {
  if (!gameActive.value) return

  // Déplacement immédiat → sensation de fluidité
  randomPosition()

  try {
    // Appel backend en arrière-plan
    const res = await axios.post('/images/clickgame/click', null, { responseType: 'text' })
    imgUrl.value = `/images/${res.data}`

  } catch (err) {
    console.error("Erreur clic :", err)
  }
}

onUnmounted(() => {
  if (timerInterval) clearInterval(timerInterval)
})
</script>


<template>
  <div class="click-game">
    <h2>ClickGame</h2>
    <p>Cliquez sur un maximum d'images en 15 secondes !</p>

    <div class="score-panel">
      <p>Score : {{ score }}</p>
      <p>Temps restant : {{ remainingTime }}s</p>
    </div>

    <button @click="startGame" :disabled="gameActive">Démarrer la partie</button>

    <div class="click-area">
      <img
        v-if="gameActive"
        :src="imgUrl"
        class="click-img"
        :style="{
          top: imgY + 'px',
          left: imgX + 'px'
        }"
        @click="handleClick"
      />
    </div>
  </div>
</template>

<style>
body {
  background-color: var(--brown);
  background-image: none;
}

.click-game {
  background-color: var(--brown);
  border-radius: var(--border-radius);
  padding: var(--padding);
  margin: var(--margin);
  text-align: center;
}

.click-game h2 {
  color: var(--yellow);
  font-size: 40px;
  margin-block: 10px;
  text-shadow:
  -0px -0px 0 var(--blue),
    0px -0px 0 var(--blue),
  -0px 0px 0 var(--blue),
    3px  3px 2px var(--blue);
}

.click-area {
  position: relative;
  width: 800px;
  height: 500px;
  background-color: var(--blue);
  margin: auto;
  margin-top: 20px;
  overflow: hidden;
  border-radius: var(--border-radius);
}

.click-img {
  position: absolute;
  width: 120px;
  height: 120px;
  object-fit: cover;
  border-radius: var(--border-radius);
  cursor: pointer;
  transition: transform 0.1s ease;
}

.click-img:hover {
  transform: scale(0.95);
}

.score-panel p {
  color: var(--yellow);
  font-size: 20px;
  margin: 5px 0;
}

button {
  margin: var(--margin);
  padding: 7px 10px 10px 10px;
  background-color: var(--yellow);
  border: 2px solid var(--brown);
  color: var(--brown);
  cursor: pointer;
}

button:disabled {
  opacity: 0.5;
  cursor: not-allowed;
}

</style>