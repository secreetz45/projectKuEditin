// Firebase Configuration for MediaMatch (KuEditin) Web Admin
// Project: mediamatchz (Indonesia - asia-southeast1)

const firebaseConfig = {
    apiKey: "AIzaSyD5IJYwVkV89tUaD2DQv8G6Bz_iuUA43ZA",
    authDomain: "mediamatchz.firebaseapp.com",
    databaseURL: "https://mediamatchz-default-rtdb.asia-southeast1.firebasedatabase.app",
    projectId: "mediamatchz",
    storageBucket: "mediamatchz.firebasestorage.app",
    messagingSenderId: "375737130180",
    appId: "1:375737130180:web:2e9f10f7bd861b3526bd91"
};

let db = null;
let auth = null;
let functions = null;
let isFirebaseLive = false;

try {
    if (typeof firebase !== 'undefined') {
        if (!firebase.apps.length) {
            firebase.initializeApp(firebaseConfig);
        }
        db = firebase.firestore();
        auth = firebase.auth();
        functions = firebase.app().functions("asia-southeast1");
        isFirebaseLive = true;
        console.log("Firebase Firestore successfully initialized for project: mediamatchz");
    } else {
        console.warn("Firebase SDK script not loaded. Running in local state mode.");
    }
} catch (e) {
    console.error("Firebase initialization error:", e);
    isFirebaseLive = false;
}
