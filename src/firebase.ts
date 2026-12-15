// src/firebase.ts
import { initializeApp } from 'firebase/app'
import { getFirestore } from 'firebase/firestore'
import { getAuth, GoogleAuthProvider, signInAnonymously, signInWithPopup, signInWithRedirect, signOut } from 'firebase/auth'

const firebaseConfig = {
  apiKey: import.meta.env.VITE_FIREBASE_API_KEY ?? '',
  authDomain: import.meta.env.VITE_FIREBASE_AUTH_DOMAIN ?? '',
  projectId: import.meta.env.VITE_FIREBASE_PROJECT_ID ?? '',
  appId: import.meta.env.VITE_FIREBASE_APP_ID ?? '',
  // optional fields (add if you have them in .env)
  storageBucket: import.meta.env.VITE_FIREBASE_STORAGE_BUCKET ?? undefined,
  messagingSenderId: import.meta.env.VITE_FIREBASE_MESSAGING_SENDER_ID ?? undefined,
  measurementId: import.meta.env.VITE_FIREBASE_MEASUREMENT_ID ?? undefined,
}

const app = initializeApp(firebaseConfig)
export const db = getFirestore(app)
export const auth = getAuth(app)

// Helper for anonymous sign‑in (called once by composable)
export const anonymousLogin = async () => {
  await signInAnonymously(auth)
}

export const googleLogin = () => {
  const provider = new GoogleAuthProvider()
  // Always use a popup during local development. This avoids redirect-state
  // handoff between localhost and firebaseapp.com while testing on a Mac.
  if (window.location.hostname === 'localhost' || window.location.hostname === '127.0.0.1') {
    return signInWithPopup(auth, provider)
  }
  const isMobile = /Android|iPhone|iPad|iPod/i.test(navigator.userAgent)
    || window.matchMedia('(display-mode: standalone)').matches
  return isMobile ? signInWithRedirect(auth, provider) : signInWithPopup(auth, provider)
}
export const logout = () => signOut(auth)
