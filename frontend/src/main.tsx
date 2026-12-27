import { createRoot } from 'react-dom/client'
import { MotionConfig } from 'framer-motion'
import '@fontsource-variable/inter/index.css'
import '@fontsource/jetbrains-mono/latin-500.css'
import './styles/main.css'
import './styles/forms.css'
import { App } from './App'
createRoot(document.getElementById('root')!).render(
  <MotionConfig reducedMotion="user">
    <App />
  </MotionConfig>,
)
import './styles/portal.css'
import './styles/details.css'
import './styles/appointment.css'
