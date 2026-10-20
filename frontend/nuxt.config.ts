// https://nuxt.com/docs/api/configuration/nuxt-config
export default defineNuxtConfig({
  modules: ['@nuxt/eslint'],

  // The application is a client of the REST API, so it is rendered in the browser only.
  ssr: false,

  devtools: { enabled: true },

  app: {
    head: {
      title: 'Lab works',
      htmlAttrs: { lang: 'en' },
      meta: [{ name: 'theme-color', content: '#0e1012' }],
      // The fonts are served by the application itself (public/fonts), so the interface looks
      // the same on a machine without internet access.
      link: [
        { rel: 'preload', href: '/fonts/hanken-grotesk-latin.woff2', as: 'font', type: 'font/woff2', crossorigin: '' },
        { rel: 'preload', href: '/fonts/jetbrains-mono-latin.woff2', as: 'font', type: 'font/woff2', crossorigin: '' },
      ],
    },
    pageTransition: { name: 'page', mode: 'out-in' },
  },

  css: ['~/assets/css/main.css'],

  // Address of the backend. The built application is served by the backend itself, so the
  // address is empty and requests go to the server the page came from. The dev server runs
  // on its own port and needs the full address ($development below).
  // The NUXT_PUBLIC_API_BASE environment variable overrides both.
  runtimeConfig: {
    public: {
      apiBase: '',
    },
  },

  compatibilityDate: '2025-07-15',

  $development: {
    runtimeConfig: {
      public: {
        apiBase: 'http://localhost:8080',
      },
    },
  },
})
