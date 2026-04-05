import i18n from 'i18next';
import { initReactI18next } from 'react-i18next';

const resources = {
  en: {
    translation: {
      // Nav
      home: 'Home', search: 'Search', login: 'Login', logout: 'Logout',
      myListings: 'My Listings', addProperty: 'Add Property', wishlist: 'Wishlist',

      // Property
      forSale: 'For Sale', plot: 'Plot', house: 'House', flat: 'Flat',
      commercial: 'Commercial', farm: 'Farm', villa: 'Villa',
      price: 'Price', area: 'Area', bedrooms: 'Bedrooms', bathrooms: 'Bathrooms',
      sqyd: 'sq.yd', pricePerSqyd: 'per sq.yd',
      verified: 'Verified', featured: 'Featured', sold: 'Sold',
      enquireNow: 'Enquire Now', bookVisit: 'Book Site Visit',
      saveProperty: 'Save Property', shareProperty: 'Share',
      similarProperties: 'Similar Properties',
      addToWishlist: 'Add to Wishlist', removeFromWishlist: 'Remove',
      viewOnMap: 'View on Map', nearbyPlaces: 'Nearby Places',
      propertyDetails: 'Property Details', amenities: 'Amenities',
      documents: 'Documents', reraNumber: 'RERA No.',
      propertyType: 'Property Type', facing: 'Facing', landmark: 'Landmark',

      // Search
      searchPlaceholder: 'Search by area, mandal or landmark...',
      filterBy: 'Filter by', sortBy: 'Sort by', minPrice: 'Min Price',
      maxPrice: 'Max Price', nearMe: 'Near Me', drawArea: 'Draw Area',
      listView: 'List', mapView: 'Map', noResults: 'No properties found',
      radius: 'Radius', mandal: 'Mandal',

      // Auth
      enterMobile: 'Enter your mobile number', enterOtp: 'Enter OTP',
      sendOtp: 'Send OTP', verifyOtp: 'Verify OTP', resendOtp: 'Resend OTP',
      iAmA: 'I am a', buyer: 'Buyer', seller: 'Seller', agent: 'Agent',
      loginSuccess: 'Login successful!',

      // Agent
      newEnquiry: 'New Enquiry', allListings: 'All Listings',
      activeListings: 'Active', soldListings: 'Sold', pendingListings: 'Pending',
      totalEnquiries: 'Total Enquiries', earnings: 'Earnings',
      markAsSold: 'Mark as Sold', editListing: 'Edit Listing',

      // Common
      loading: 'Loading...', error: 'Something went wrong', retry: 'Retry',
      save: 'Save', cancel: 'Cancel', submit: 'Submit', next: 'Next', back: 'Back',
      upload: 'Upload', uploading: 'Uploading...', delete: 'Delete',
      yes: 'Yes', no: 'No', ok: 'OK', close: 'Close',
      kadapaDistrict: 'YSR Kadapa District, Andhra Pradesh',
    }
  },
  te: {
    translation: {
      // Nav
      home: 'హోమ్', search: 'వెతకండి', login: 'లాగిన్', logout: 'లాగ్అవుట్',
      myListings: 'నా లిస్టింగ్స్', addProperty: 'ఆస్తి జోడించండి', wishlist: 'విష్‌లిస్ట్',

      // Property
      forSale: 'అమ్మకానికి', plot: 'ప్లాట్', house: 'ఇల్లు', flat: 'ఫ్లాట్',
      commercial: 'వాణిజ్యం', farm: 'వ్యవసాయ భూమి', villa: 'విల్లా',
      price: 'ధర', area: 'విస్తీర్ణం', bedrooms: 'బెడ్‌రూమ్‌లు', bathrooms: 'బాత్‌రూమ్‌లు',
      sqyd: 'చ.గజాలు', pricePerSqyd: 'చ.గజానికి',
      verified: 'ధృవీకరించబడింది', featured: 'ఫీచర్డ్', sold: 'అమ్ముడైంది',
      enquireNow: 'ఇప్పుడే అడగండి', bookVisit: 'సైట్ విజిట్ బుక్ చేయండి',
      saveProperty: 'సేవ్ చేయండి', shareProperty: 'షేర్ చేయండి',
      similarProperties: 'ఇలాంటి ఆస్తులు',
      addToWishlist: 'విష్‌లిస్ట్‌కు జోడించండి',
      viewOnMap: 'మ్యాప్‌లో చూడండి', nearbyPlaces: 'దగ్గర్లో ఉన్న ప్రదేశాలు',
      propertyDetails: 'ఆస్తి వివరాలు', amenities: 'సౌకర్యాలు',
      documents: 'పత్రాలు', reraNumber: 'RERA నెంబర్',

      // Search
      searchPlaceholder: 'ప్రాంతం, మండలం లేదా ల్యాండ్‌మార్క్ వెతకండి...',
      filterBy: 'ఫిల్టర్', sortBy: 'క్రమబద్ధం', minPrice: 'కనీస ధర',
      maxPrice: 'గరిష్ట ధర', nearMe: 'నా దగ్గర', drawArea: 'ప్రాంతం గీయండి',
      listView: 'జాబితా', mapView: 'మ్యాప్', noResults: 'ఆస్తులు కనుగొనబడలేదు',

      // Auth
      enterMobile: 'మీ మొబైల్ నంబర్ నమోదు చేయండి',
      enterOtp: 'OTP నమోదు చేయండి', sendOtp: 'OTP పంపండి',
      verifyOtp: 'OTP నిర్ధారించండి', resendOtp: 'OTP మళ్ళీ పంపండి',
      iAmA: 'నేను', buyer: 'కొనుగోలుదారు', seller: 'విక్రేత', agent: 'ఏజెంట్',

      // Common
      loading: 'లోడ్ అవుతోంది...', error: 'లోపం సంభవించింది', retry: 'మళ్ళీ ప్రయత్నించండి',
      save: 'సేవ్', cancel: 'రద్దు', submit: 'సమర్పించు', next: 'తదుపరి', back: 'వెనక్కి',
      upload: 'అప్‌లోడ్', uploading: 'అప్‌లోడ్ అవుతోంది...', delete: 'తొలగించు',
      kadapaDistrict: 'వైఎస్ఆర్ కడప జిల్లా, ఆంధ్రప్రదేశ్',
    }
  }
};

i18n.use(initReactI18next).init({
  resources,
  lng: localStorage.getItem('lang') || 'en',
  fallbackLng: 'en',
  interpolation: { escapeValue: false },
});

export default i18n;
