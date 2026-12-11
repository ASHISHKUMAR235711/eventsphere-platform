import i18n from 'i18next';
import { initReactI18next } from 'react-i18next';

const resources = {
  en: {
    translation: {
      brand: 'EventSphere',
      tagline: 'Discover. Reserve. Experience.',
      nav: {
        discover: 'Discover',
        myBookings: 'My Bookings',
        dashboard: 'Dashboard',
        manager: 'Manager',
        admin: 'Admin',
        login: 'Sign In',
        register: 'Get Started',
        logout: 'Sign Out',
      },
      hero: {
        title: 'Curated Live Experiences Across India',
        subtitle: 'Concerts, tech summits, championship sports, and theatre — reserved with real-time seat locking.',
        cta: 'Explore Events',
      },
      common: {
        searchPlaceholder: 'Search events, cities, venues, or codes...',
        bookNow: 'Reserve & Book',
        loading: 'Loading...',
        noEvents: 'No events match your filters.',
        inr: '₹',
        free: 'Free',
      },
      booking: {
        CONFIRMED: 'Confirmed',
        PENDING: 'Pending',
        CANCELLED: 'Cancelled',
        EXPIRED: 'Expired',
        FAILED: 'Failed',
      },
    },
  },
  hi: {
    translation: {
      brand: 'EventSphere',
      tagline: 'खोजें। आरक्षित करें। अनुभव करें।',
      nav: {
        discover: 'इवेंट्स खोजें',
        myBookings: 'मेरी बुकिंग',
        dashboard: 'डैशबोर्ड',
        manager: 'प्रबंधक',
        admin: 'एडमिन',
        login: 'लॉग इन',
        register: 'शुरू करें',
        logout: 'लॉग आउट',
      },
      hero: {
        title: 'भारत भर में चुनिंदा लाइव अनुभव',
        subtitle: 'कॉन्सर्ट, टेक समिट, खेल और थिएटर — रीयल-टाइम सीट लॉकिंग के साथ।',
        cta: 'इवेंट्स देखें',
      },
      common: {
        searchPlaceholder: 'इवेंट, शहर या स्थान खोजें...',
        bookNow: 'सीट आरक्षित करें',
        loading: 'लोड हो रहा है...',
        noEvents: 'कोई इवेंट नहीं मिला।',
        inr: '₹',
        free: 'निःशुल्क',
      },
      booking: {
        CONFIRMED: 'पुष्ट',
        PENDING: 'लंबित',
        CANCELLED: 'रद्द',
        EXPIRED: 'समाप्त',
        FAILED: 'विफल',
      },
    },
  },
  pa: {
    translation: {
      brand: 'EventSphere',
      tagline: 'ਖੋਜੋ। ਰਾਖਵਾਂ ਕਰੋ। ਅਨੁਭਵ ਕਰੋ।',
      nav: {
        discover: 'ਇਵੈਂਟਸ ਖੋਜੋ',
        myBookings: 'ਮੇਰੀਆਂ ਬੁਕਿੰਗਾਂ',
        dashboard: 'ਡੈਸ਼ਬੋਰਡ',
        manager: 'ਮੈਨੇਜਰ',
        admin: 'ਐਡਮਿਨ',
        login: 'ਲਾਗ ਇਨ',
        register: 'ਸ਼ੁਰੂ ਕਰੋ',
        logout: 'ਲਾਗ ਆਉਟ',
      },
      hero: {
        title: 'ਭਾਰਤ ਭਰ ਵਿੱਚ ਚੁਣੇ ਹੋਏ ਲਾਈਵ ਅਨੁਭਵ',
        subtitle: 'ਕੰਸਰਟ, ਟੈਕ ਸੰਮੇਲਨ, ਖੇਡਾਂ ਅਤੇ ਥੀਏਟਰ — ਰੀਅਲ-ਟਾਈਮ ਸੀਟ ਲਾਕਿੰਗ ਨਾਲ।',
        cta: 'ਇਵੈਂਟਸ ਵੇਖੋ',
      },
      common: {
        searchPlaceholder: 'ਇਵੈਂਟ, ਸ਼ਹਿਰ ਜਾਂ ਸਥਾਨ ਖੋਜੋ...',
        bookNow: 'ਸੀਟ ਬੁੱਕ ਕਰੋ',
        loading: 'ਲੋਡ ਹੋ ਰਿਹਾ ਹੈ...',
        noEvents: 'ਕੋਈ ਇਵੈਂਟ ਨਹੀਂ ਮਿਲਿਆ।',
        inr: '₹',
        free: 'ਮੁਫ਼ਤ',
      },
      booking: {
        CONFIRMED: 'ਪੱਕਾ',
        PENDING: 'ਬਕਾਇਆ',
        CANCELLED: 'ਰੱਦ',
        EXPIRED: 'ਮਿਆਦ ਪੁੱਗੀ',
        FAILED: 'ਅਸਫਲ',
      },
    },
  },
};

i18n.use(initReactI18next).init({
  resources,
  lng: localStorage.getItem('es_lang') || 'en',
  fallbackLng: 'en',
  interpolation: { escapeValue: false },
});

export default i18n;
