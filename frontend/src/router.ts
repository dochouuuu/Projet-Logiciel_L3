import { createRouter, createWebHistory } from 'vue-router';

import type { RouteRecordRaw } from 'vue-router';

// Définition des routes
const routes: Array<RouteRecordRaw> = [
  {
    path: '/home',
    name: 'home',
    component: () => import(
      './components/Home.vue'),  // Page d'accueil (avec galerie et upload)
    props: true,
  },
  {
    path: '/gallery',
    name: 'gallery',
    component: () =>
      import('./components/ImageGallery.vue'),  // Vue pour la galerie
  },
  {
    path: '/upload',
    name: 'upload',
    component: () =>
      import('./components/ImageUpload.vue'),  // Vue pour l'upload
  },

  {
    path: '/delete',
    name: 'delete',
    component: () => import(
      './components/ImageDelete.vue'),  // Vue pour la suppression d'une image
  },

  {
    path: '/image',
    name: 'image',
    component: () =>
      import('./components/ImageDetails.vue'),  // Vue de l'image en détail
  },

  {
    path: '/search',
    name: 'search',
    component: () => import(
      './components/SearchView.vue'),  // Vue pour la recherche d'une image
  },

  {
    path: '/game',
    name: 'game',
    component: () => import(
      './components/GameView.vue'),  // Vue pour la recherche d'une image
  },


  {
    path: '/clickgame/start',
    name: 'clickgame',
    component: () => import(
      './components/ClickGame.vue'),  // Vue pour la recherche d'une image
  },

  { path: '/', redirect: '/home' }
];

// Création du router
const router = createRouter({
  history: createWebHistory(),
  routes,
});

export default router;