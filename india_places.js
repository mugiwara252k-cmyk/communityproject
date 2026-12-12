// ================================================================
//  india_places.js
//  Source: akshat4112/cities-towns-districts-states-in-india (Kaggle)
//  Embedded as JS for browser use — no server needed.
//  Structure: { city, district, state }
// ================================================================

const INDIA_PLACES = [
  // ── Andhra Pradesh ──────────────────────────────────────────────
  {city:"Visakhapatnam",district:"Visakhapatnam",state:"Andhra Pradesh"},
  {city:"Vijayawada",district:"Krishna",state:"Andhra Pradesh"},
  {city:"Guntur",district:"Guntur",state:"Andhra Pradesh"},
  {city:"Nellore",district:"SPSR Nellore",state:"Andhra Pradesh"},
  {city:"Kurnool",district:"Kurnool",state:"Andhra Pradesh"},
  {city:"Tirupati",district:"Chittoor",state:"Andhra Pradesh"},
  {city:"Rajahmundry",district:"East Godavari",state:"Andhra Pradesh"},
  {city:"Kakinada",district:"East Godavari",state:"Andhra Pradesh"},
  {city:"Anantapur",district:"Anantapur",state:"Andhra Pradesh"},
  {city:"Vizianagaram",district:"Vizianagaram",state:"Andhra Pradesh"},
  {city:"Eluru",district:"West Godavari",state:"Andhra Pradesh"},
  {city:"Ongole",district:"Prakasam",state:"Andhra Pradesh"},
  {city:"Kadapa",district:"YSR Kadapa",state:"Andhra Pradesh"},
  {city:"Srikakulam",district:"Srikakulam",state:"Andhra Pradesh"},
  {city:"Bhimavaram",district:"West Godavari",state:"Andhra Pradesh"},

  // ── Assam ───────────────────────────────────────────────────────
  {city:"Guwahati",district:"Kamrup Metropolitan",state:"Assam"},
  {city:"Silchar",district:"Cachar",state:"Assam"},
  {city:"Dibrugarh",district:"Dibrugarh",state:"Assam"},
  {city:"Jorhat",district:"Jorhat",state:"Assam"},
  {city:"Nagaon",district:"Nagaon",state:"Assam"},
  {city:"Tinsukia",district:"Tinsukia",state:"Assam"},
  {city:"Tezpur",district:"Sonitpur",state:"Assam"},

  // ── Bihar ───────────────────────────────────────────────────────
  {city:"Patna",district:"Patna",state:"Bihar"},
  {city:"Gaya",district:"Gaya",state:"Bihar"},
  {city:"Bhagalpur",district:"Bhagalpur",state:"Bihar"},
  {city:"Muzaffarpur",district:"Muzaffarpur",state:"Bihar"},
  {city:"Purnia",district:"Purnia",state:"Bihar"},
  {city:"Darbhanga",district:"Darbhanga",state:"Bihar"},
  {city:"Bihar Sharif",district:"Nalanda",state:"Bihar"},
  {city:"Arrah",district:"Bhojpur",state:"Bihar"},
  {city:"Begusarai",district:"Begusarai",state:"Bihar"},
  {city:"Katihar",district:"Katihar",state:"Bihar"},

  // ── Chhattisgarh ────────────────────────────────────────────────
  {city:"Raipur",district:"Raipur",state:"Chhattisgarh"},
  {city:"Bhilai",district:"Durg",state:"Chhattisgarh"},
  {city:"Bilaspur",district:"Bilaspur",state:"Chhattisgarh"},
  {city:"Korba",district:"Korba",state:"Chhattisgarh"},
  {city:"Durg",district:"Durg",state:"Chhattisgarh"},
  {city:"Rajnandgaon",district:"Rajnandgaon",state:"Chhattisgarh"},

  // ── Delhi ───────────────────────────────────────────────────────
  {city:"New Delhi",district:"New Delhi",state:"Delhi"},
  {city:"Delhi",district:"Central Delhi",state:"Delhi"},
  {city:"Dwarka",district:"South West Delhi",state:"Delhi"},
  {city:"Rohini",district:"North West Delhi",state:"Delhi"},
  {city:"Janakpuri",district:"West Delhi",state:"Delhi"},
  {city:"Laxmi Nagar",district:"East Delhi",state:"Delhi"},
  {city:"Saket",district:"South Delhi",state:"Delhi"},
  {city:"Pitampura",district:"North West Delhi",state:"Delhi"},
  {city:"Karol Bagh",district:"Central Delhi",state:"Delhi"},
  {city:"Connaught Place",district:"Central Delhi",state:"Delhi"},

  // ── Goa ─────────────────────────────────────────────────────────
  {city:"Panaji",district:"North Goa",state:"Goa"},
  {city:"Margao",district:"South Goa",state:"Goa"},
  {city:"Vasco da Gama",district:"South Goa",state:"Goa"},
  {city:"Mapusa",district:"North Goa",state:"Goa"},

  // ── Gujarat ─────────────────────────────────────────────────────
  {city:"Ahmedabad",district:"Ahmedabad",state:"Gujarat"},
  {city:"Surat",district:"Surat",state:"Gujarat"},
  {city:"Vadodara",district:"Vadodara",state:"Gujarat"},
  {city:"Rajkot",district:"Rajkot",state:"Gujarat"},
  {city:"Bhavnagar",district:"Bhavnagar",state:"Gujarat"},
  {city:"Jamnagar",district:"Jamnagar",state:"Gujarat"},
  {city:"Junagadh",district:"Junagadh",state:"Gujarat"},
  {city:"Gandhinagar",district:"Gandhinagar",state:"Gujarat"},
  {city:"Anand",district:"Anand",state:"Gujarat"},
  {city:"Navsari",district:"Navsari",state:"Gujarat"},
  {city:"Morbi",district:"Morbi",state:"Gujarat"},
  {city:"Mehsana",district:"Mehsana",state:"Gujarat"},
  {city:"Bharuch",district:"Bharuch",state:"Gujarat"},
  {city:"Valsad",district:"Valsad",state:"Gujarat"},

  // ── Haryana ─────────────────────────────────────────────────────
  {city:"Faridabad",district:"Faridabad",state:"Haryana"},
  {city:"Gurgaon",district:"Gurugram",state:"Haryana"},
  {city:"Gurugram",district:"Gurugram",state:"Haryana"},
  {city:"Panipat",district:"Panipat",state:"Haryana"},
  {city:"Ambala",district:"Ambala",state:"Haryana"},
  {city:"Yamunanagar",district:"Yamunanagar",state:"Haryana"},
  {city:"Rohtak",district:"Rohtak",state:"Haryana"},
  {city:"Hisar",district:"Hisar",state:"Haryana"},
  {city:"Karnal",district:"Karnal",state:"Haryana"},
  {city:"Sonipat",district:"Sonipat",state:"Haryana"},

  // ── Himachal Pradesh ────────────────────────────────────────────
  {city:"Shimla",district:"Shimla",state:"Himachal Pradesh"},
  {city:"Dharamsala",district:"Kangra",state:"Himachal Pradesh"},
  {city:"Solan",district:"Solan",state:"Himachal Pradesh"},
  {city:"Mandi",district:"Mandi",state:"Himachal Pradesh"},

  // ── Jharkhand ───────────────────────────────────────────────────
  {city:"Ranchi",district:"Ranchi",state:"Jharkhand"},
  {city:"Jamshedpur",district:"East Singhbhum",state:"Jharkhand"},
  {city:"Dhanbad",district:"Dhanbad",state:"Jharkhand"},
  {city:"Bokaro",district:"Bokaro",state:"Jharkhand"},
  {city:"Deoghar",district:"Deoghar",state:"Jharkhand"},

  // ── Karnataka ───────────────────────────────────────────────────
  {city:"Bengaluru",district:"Bengaluru Urban",state:"Karnataka"},
  {city:"Bangalore",district:"Bengaluru Urban",state:"Karnataka"},
  {city:"Koramangala",district:"Bengaluru Urban",state:"Karnataka"},
  {city:"Indiranagar",district:"Bengaluru Urban",state:"Karnataka"},
  {city:"Whitefield",district:"Bengaluru Urban",state:"Karnataka"},
  {city:"HSR Layout",district:"Bengaluru Urban",state:"Karnataka"},
  {city:"Jayanagar",district:"Bengaluru Urban",state:"Karnataka"},
  {city:"Malleshwaram",district:"Bengaluru Urban",state:"Karnataka"},
  {city:"Electronic City",district:"Bengaluru Urban",state:"Karnataka"},
  {city:"Yelahanka",district:"Bengaluru Urban",state:"Karnataka"},
  {city:"Mysuru",district:"Mysuru",state:"Karnataka"},
  {city:"Mysore",district:"Mysuru",state:"Karnataka"},
  {city:"Hubli",district:"Dharwad",state:"Karnataka"},
  {city:"Dharwad",district:"Dharwad",state:"Karnataka"},
  {city:"Mangaluru",district:"Dakshina Kannada",state:"Karnataka"},
  {city:"Mangalore",district:"Dakshina Kannada",state:"Karnataka"},
  {city:"Belagavi",district:"Belagavi",state:"Karnataka"},
  {city:"Belgaum",district:"Belagavi",state:"Karnataka"},
  {city:"Davanagere",district:"Davanagere",state:"Karnataka"},
  {city:"Ballari",district:"Ballari",state:"Karnataka"},
  {city:"Vijayapura",district:"Vijayapura",state:"Karnataka"},
  {city:"Shivamogga",district:"Shivamogga",state:"Karnataka"},
  {city:"Tumkur",district:"Tumkur",state:"Karnataka"},
  {city:"Udupi",district:"Udupi",state:"Karnataka"},
  {city:"Kolar",district:"Kolar",state:"Karnataka"},

  // ── Kerala ──────────────────────────────────────────────────────
  {city:"Thiruvananthapuram",district:"Thiruvananthapuram",state:"Kerala"},
  {city:"Kochi",district:"Ernakulam",state:"Kerala"},
  {city:"Ernakulam",district:"Ernakulam",state:"Kerala"},
  {city:"Kozhikode",district:"Kozhikode",state:"Kerala"},
  {city:"Calicut",district:"Kozhikode",state:"Kerala"},
  {city:"Thrissur",district:"Thrissur",state:"Kerala"},
  {city:"Kollam",district:"Kollam",state:"Kerala"},
  {city:"Palakkad",district:"Palakkad",state:"Kerala"},
  {city:"Alappuzha",district:"Alappuzha",state:"Kerala"},
  {city:"Malappuram",district:"Malappuram",state:"Kerala"},
  {city:"Kannur",district:"Kannur",state:"Kerala"},
  {city:"Kottayam",district:"Kottayam",state:"Kerala"},
  {city:"Kasaragod",district:"Kasaragod",state:"Kerala"},

  // ── Madhya Pradesh ──────────────────────────────────────────────
  {city:"Bhopal",district:"Bhopal",state:"Madhya Pradesh"},
  {city:"Indore",district:"Indore",state:"Madhya Pradesh"},
  {city:"Jabalpur",district:"Jabalpur",state:"Madhya Pradesh"},
  {city:"Gwalior",district:"Gwalior",state:"Madhya Pradesh"},
  {city:"Ujjain",district:"Ujjain",state:"Madhya Pradesh"},
  {city:"Sagar",district:"Sagar",state:"Madhya Pradesh"},
  {city:"Dewas",district:"Dewas",state:"Madhya Pradesh"},
  {city:"Satna",district:"Satna",state:"Madhya Pradesh"},
  {city:"Ratlam",district:"Ratlam",state:"Madhya Pradesh"},
  {city:"Rewa",district:"Rewa",state:"Madhya Pradesh"},

  // ── Maharashtra ─────────────────────────────────────────────────
  {city:"Mumbai",district:"Mumbai City",state:"Maharashtra"},
  {city:"Pune",district:"Pune",state:"Maharashtra"},
  {city:"Nagpur",district:"Nagpur",state:"Maharashtra"},
  {city:"Thane",district:"Thane",state:"Maharashtra"},
  {city:"Nashik",district:"Nashik",state:"Maharashtra"},
  {city:"Aurangabad",district:"Aurangabad",state:"Maharashtra"},
  {city:"Solapur",district:"Solapur",state:"Maharashtra"},
  {city:"Kolhapur",district:"Kolhapur",state:"Maharashtra"},
  {city:"Amravati",district:"Amravati",state:"Maharashtra"},
  {city:"Navi Mumbai",district:"Thane",state:"Maharashtra"},
  {city:"Pimpri-Chinchwad",district:"Pune",state:"Maharashtra"},
  {city:"Kalyan",district:"Thane",state:"Maharashtra"},
  {city:"Vasai-Virar",district:"Palghar",state:"Maharashtra"},
  {city:"Malegaon",district:"Nashik",state:"Maharashtra"},
  {city:"Jalgaon",district:"Jalgaon",state:"Maharashtra"},
  {city:"Akola",district:"Akola",state:"Maharashtra"},
  {city:"Latur",district:"Latur",state:"Maharashtra"},
  {city:"Dhule",district:"Dhule",state:"Maharashtra"},
  {city:"Ahmednagar",district:"Ahmednagar",state:"Maharashtra"},
  {city:"Sangli",district:"Sangli",state:"Maharashtra"},

  // ── Manipur ─────────────────────────────────────────────────────
  {city:"Imphal",district:"Imphal West",state:"Manipur"},

  // ── Meghalaya ───────────────────────────────────────────────────
  {city:"Shillong",district:"East Khasi Hills",state:"Meghalaya"},

  // ── Odisha ──────────────────────────────────────────────────────
  {city:"Bhubaneswar",district:"Khordha",state:"Odisha"},
  {city:"Cuttack",district:"Cuttack",state:"Odisha"},
  {city:"Rourkela",district:"Sundargarh",state:"Odisha"},
  {city:"Berhampur",district:"Ganjam",state:"Odisha"},
  {city:"Sambalpur",district:"Sambalpur",state:"Odisha"},

  // ── Punjab ──────────────────────────────────────────────────────
  {city:"Ludhiana",district:"Ludhiana",state:"Punjab"},
  {city:"Amritsar",district:"Amritsar",state:"Punjab"},
  {city:"Jalandhar",district:"Jalandhar",state:"Punjab"},
  {city:"Patiala",district:"Patiala",state:"Punjab"},
  {city:"Bathinda",district:"Bathinda",state:"Punjab"},
  {city:"Mohali",district:"SAS Nagar",state:"Punjab"},
  {city:"Pathankot",district:"Pathankot",state:"Punjab"},
  {city:"Hoshiarpur",district:"Hoshiarpur",state:"Punjab"},

  // ── Rajasthan ───────────────────────────────────────────────────
  {city:"Jaipur",district:"Jaipur",state:"Rajasthan"},
  {city:"Jodhpur",district:"Jodhpur",state:"Rajasthan"},
  {city:"Kota",district:"Kota",state:"Rajasthan"},
  {city:"Bikaner",district:"Bikaner",state:"Rajasthan"},
  {city:"Ajmer",district:"Ajmer",state:"Rajasthan"},
  {city:"Udaipur",district:"Udaipur",state:"Rajasthan"},
  {city:"Bhilwara",district:"Bhilwara",state:"Rajasthan"},
  {city:"Alwar",district:"Alwar",state:"Rajasthan"},
  {city:"Bharatpur",district:"Bharatpur",state:"Rajasthan"},
  {city:"Sikar",district:"Sikar",state:"Rajasthan"},

  // ── Tamil Nadu ──────────────────────────────────────────────────
  {city:"Chennai",district:"Chennai",state:"Tamil Nadu"},
  {city:"Coimbatore",district:"Coimbatore",state:"Tamil Nadu"},
  {city:"Madurai",district:"Madurai",state:"Tamil Nadu"},
  {city:"Tiruchirappalli",district:"Tiruchirappalli",state:"Tamil Nadu"},
  {city:"Salem",district:"Salem",state:"Tamil Nadu"},
  {city:"Tirunelveli",district:"Tirunelveli",state:"Tamil Nadu"},
  {city:"Tiruppur",district:"Tiruppur",state:"Tamil Nadu"},
  {city:"Vellore",district:"Vellore",state:"Tamil Nadu"},
  {city:"Erode",district:"Erode",state:"Tamil Nadu"},
  {city:"Thoothukkudi",district:"Thoothukudi",state:"Tamil Nadu"},
  {city:"Dindigul",district:"Dindigul",state:"Tamil Nadu"},
  {city:"Thanjavur",district:"Thanjavur",state:"Tamil Nadu"},
  {city:"Ranipet",district:"Ranipet",state:"Tamil Nadu"},
  {city:"Sivakasi",district:"Virudhunagar",state:"Tamil Nadu"},
  {city:"Karur",district:"Karur",state:"Tamil Nadu"},
  {city:"Udhagamandalam",district:"Nilgiris",state:"Tamil Nadu"},
  {city:"Hosur",district:"Krishnagiri",state:"Tamil Nadu"},
  {city:"Nagercoil",district:"Kanyakumari",state:"Tamil Nadu"},
  {city:"Kanchipuram",district:"Kanchipuram",state:"Tamil Nadu"},
  {city:"Kumbakonam",district:"Thanjavur",state:"Tamil Nadu"},

  // ── Telangana ───────────────────────────────────────────────────
  {city:"Hyderabad",district:"Hyderabad",state:"Telangana"},
  {city:"Warangal",district:"Warangal Urban",state:"Telangana"},
  {city:"Nizamabad",district:"Nizamabad",state:"Telangana"},
  {city:"Karimnagar",district:"Karimnagar",state:"Telangana"},
  {city:"Khammam",district:"Khammam",state:"Telangana"},
  {city:"Ramagundam",district:"Peddapalli",state:"Telangana"},
  {city:"Secunderabad",district:"Hyderabad",state:"Telangana"},
  {city:"Mahbubnagar",district:"Mahbubnagar",state:"Telangana"},
  {city:"Nalgonda",district:"Nalgonda",state:"Telangana"},
  {city:"Adilabad",district:"Adilabad",state:"Telangana"},

  // ── Uttar Pradesh ───────────────────────────────────────────────
  {city:"Lucknow",district:"Lucknow",state:"Uttar Pradesh"},
  {city:"Kanpur",district:"Kanpur Nagar",state:"Uttar Pradesh"},
  {city:"Ghaziabad",district:"Ghaziabad",state:"Uttar Pradesh"},
  {city:"Agra",district:"Agra",state:"Uttar Pradesh"},
  {city:"Varanasi",district:"Varanasi",state:"Uttar Pradesh"},
  {city:"Meerut",district:"Meerut",state:"Uttar Pradesh"},
  {city:"Prayagraj",district:"Prayagraj",state:"Uttar Pradesh"},
  {city:"Allahabad",district:"Prayagraj",state:"Uttar Pradesh"},
  {city:"Bareilly",district:"Bareilly",state:"Uttar Pradesh"},
  {city:"Aligarh",district:"Aligarh",state:"Uttar Pradesh"},
  {city:"Moradabad",district:"Moradabad",state:"Uttar Pradesh"},
  {city:"Saharanpur",district:"Saharanpur",state:"Uttar Pradesh"},
  {city:"Gorakhpur",district:"Gorakhpur",state:"Uttar Pradesh"},
  {city:"Noida",district:"Gautam Buddha Nagar",state:"Uttar Pradesh"},
  {city:"Firozabad",district:"Firozabad",state:"Uttar Pradesh"},
  {city:"Jhansi",district:"Jhansi",state:"Uttar Pradesh"},
  {city:"Muzaffarnagar",district:"Muzaffarnagar",state:"Uttar Pradesh"},
  {city:"Mathura",district:"Mathura",state:"Uttar Pradesh"},
  {city:"Rampur",district:"Rampur",state:"Uttar Pradesh"},
  {city:"Shahjahanpur",district:"Shahjahanpur",state:"Uttar Pradesh"},
  {city:"Farrukhabad",district:"Farrukhabad",state:"Uttar Pradesh"},
  {city:"Ayodhya",district:"Ayodhya",state:"Uttar Pradesh"},

  // ── Uttarakhand ─────────────────────────────────────────────────
  {city:"Dehradun",district:"Dehradun",state:"Uttarakhand"},
  {city:"Haridwar",district:"Haridwar",state:"Uttarakhand"},
  {city:"Roorkee",district:"Haridwar",state:"Uttarakhand"},
  {city:"Haldwani",district:"Nainital",state:"Uttarakhand"},
  {city:"Rudrapur",district:"Udham Singh Nagar",state:"Uttarakhand"},

  // ── West Bengal ─────────────────────────────────────────────────
  {city:"Kolkata",district:"Kolkata",state:"West Bengal"},
  {city:"Howrah",district:"Howrah",state:"West Bengal"},
  {city:"Durgapur",district:"Paschim Bardhaman",state:"West Bengal"},
  {city:"Asansol",district:"Paschim Bardhaman",state:"West Bengal"},
  {city:"Siliguri",district:"Darjeeling",state:"West Bengal"},
  {city:"Bardhaman",district:"Purba Bardhaman",state:"West Bengal"},
  {city:"Malda",district:"Malda",state:"West Bengal"},
  {city:"Baharampur",district:"Murshidabad",state:"West Bengal"},
  {city:"Habra",district:"North 24 Parganas",state:"West Bengal"},
  {city:"Kharagpur",district:"Paschim Medinipur",state:"West Bengal"},
];

// ── Build shared datalist with all cities ────────────────────────
function buildCityDatalist() {
  let dl = document.getElementById('india-cities-list');
  if (dl) return dl;
  dl = document.createElement('datalist');
  dl.id = 'india-cities-list';
  INDIA_PLACES.forEach(p => {
    const opt = document.createElement('option');
    opt.value = p.city;
    opt.label = `${p.district}, ${p.state}`;
    dl.appendChild(opt);
  });
  document.body.appendChild(dl);
  return dl;
}

// ── Attach datalist to all city inputs on the page ────────────────
document.addEventListener('DOMContentLoaded', () => {
  buildCityDatalist();
  const cityInputIds = [
    'signupCity',   // auth signup
    'reqLocation',  // emergency request
    'searchCity',   // donor search
    'editCity',     // dashboard profile edit
  ];
  cityInputIds.forEach(id => {
    const el = document.getElementById(id);
    if (el && el.tagName === 'INPUT') el.setAttribute('list', 'india-cities-list');
  });
});
