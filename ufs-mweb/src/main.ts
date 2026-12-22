import './assets/main.css'
import './assets/styles/aurum.css'
import { createApp } from 'vue'
import { createPinia } from 'pinia'

import App from './App.vue'
import router from './router'

// Font Awesome
import { library } from '@fortawesome/fontawesome-svg-core'
import { FontAwesomeIcon } from '@fortawesome/vue-fontawesome'

// 导入所需图标（按需引入）
import { faCube } from '@fortawesome/free-solid-svg-icons/faCube'
import { faGaugeHigh } from '@fortawesome/free-solid-svg-icons/faGaugeHigh'
import { faBoxes } from '@fortawesome/free-solid-svg-icons/faBoxes'
import { faCoins } from '@fortawesome/free-solid-svg-icons/faCoins'
import { faBullhorn } from '@fortawesome/free-solid-svg-icons/faBullhorn'
import { faFileLines } from '@fortawesome/free-solid-svg-icons/faFileLines'
import { faSliders } from '@fortawesome/free-solid-svg-icons/faSliders'
import { faChartPie } from '@fortawesome/free-solid-svg-icons/faChartPie'
import { faChartLine } from '@fortawesome/free-solid-svg-icons/faChartLine'
import { faUsers } from '@fortawesome/free-solid-svg-icons/faUsers'
import { faBoxArchive } from '@fortawesome/free-solid-svg-icons/faBoxArchive'
import { faGear } from '@fortawesome/free-solid-svg-icons/faGear'
import { faWallet } from '@fortawesome/free-solid-svg-icons/faWallet'
import { faCubes } from '@fortawesome/free-solid-svg-icons/faCubes'
import { faChartSimple } from '@fortawesome/free-solid-svg-icons/faChartSimple'
import { faListUl } from '@fortawesome/free-solid-svg-icons/faListUl'
import { faChevronRight } from '@fortawesome/free-solid-svg-icons/faChevronRight'
import { faCircleCheck } from '@fortawesome/free-solid-svg-icons/faCircleCheck'
import { faClipboardList } from '@fortawesome/free-solid-svg-icons/faClipboardList'
import { faCheck } from '@fortawesome/free-solid-svg-icons/faCheck'
import { faBolt } from '@fortawesome/free-solid-svg-icons/faBolt'
import { faPlusCircle } from '@fortawesome/free-solid-svg-icons/faPlusCircle'
import { faFileInvoice } from '@fortawesome/free-solid-svg-icons/faFileInvoice'
import { faUserPlus } from '@fortawesome/free-solid-svg-icons/faUserPlus'
import { faCog } from '@fortawesome/free-solid-svg-icons/faCog'
import { faEnvelope } from '@fortawesome/free-solid-svg-icons/faEnvelope'
import { faPrint } from '@fortawesome/free-solid-svg-icons/faPrint'
import { faArrowUp } from '@fortawesome/free-solid-svg-icons/faArrowUp'
import { faArrowDown } from '@fortawesome/free-solid-svg-icons/faArrowDown'

library.add(
  faCube,
  faGaugeHigh,
  faBoxes,
  faCoins,
  faBullhorn,
  faFileLines,
  faSliders,
  faChartPie,
  faChartLine,
  faUsers,
  faBoxArchive,
  faGear,
  faWallet,
  faCubes,
  faChartSimple,
  faListUl,
  faChevronRight,
  faCircleCheck,
  faClipboardList,
  faCheck,
  faBolt,
  faPlusCircle,
  faFileInvoice,
  faUserPlus,
  faCog,
  faEnvelope,
  faPrint,
  faArrowUp,
  faArrowDown,
)

const app = createApp(App)

app.component('font-awesome-icon', FontAwesomeIcon)
app.use(createPinia())
app.use(router)

app.mount('#app')
