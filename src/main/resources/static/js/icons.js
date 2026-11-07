'use strict';
window.pcIcon = (name,cls='') => {
 const paths={
 keyboard:'<rect x="2" y="6" width="20" height="12" rx="2"/><path d="M5 10h1m3 0h1m3 0h1m3 0h1M5 14h2m3 0h4m3 0h1"/>',
 mouse:'<rect x="6" y="2" width="12" height="20" rx="6"/><path d="M12 2v7M6 10h12"/>',
 speaker:'<rect x="5" y="2" width="14" height="20" rx="2"/><circle cx="12" cy="15" r="4"/><circle cx="12" cy="6" r="1"/>',
 headphones:'<path d="M4 14v-3a8 8 0 0 1 16 0v3"/><rect x="3" y="12" width="4" height="8" rx="2"/><rect x="17" y="12" width="4" height="8" rx="2"/>',
 camera:'<rect x="3" y="5" width="18" height="12" rx="3"/><circle cx="12" cy="11" r="3"/><path d="M12 17v4m-5 0h10"/>',
 microphone:'<rect x="8" y="2" width="8" height="13" rx="4"/><path d="M5 11v1a7 7 0 0 0 14 0v-1M12 19v3m-4 0h8"/>',
 'monitor-arm':'<rect x="10" y="2" width="12" height="9" rx="1"/><path d="M16 11v4H5v7M2 22h7M5 15V8h5"/>',

 microchip:'<rect x="6" y="6" width="12" height="12" rx="2"/><rect x="9" y="9" width="6" height="6" rx="1"/><path d="M9 2v4m6-4v4M9 18v4m6-4v4M2 9h4m-4 6h4m12-6h4m-4 6h4"/>',
 server:'<rect x="4" y="3" width="16" height="18" rx="2"/><rect x="7" y="6" width="7" height="7" rx="1"/><path d="M17 6v8M7 17h10M7 20v-3"/>',
 memory:'<rect x="2" y="6" width="20" height="11" rx="2"/><path d="M5 9v5m4-5v5m6-5v5m4-5v5M5 17v3m4-3v3m6-3v3m4-3v3"/>',
 display:'<rect x="2" y="5" width="20" height="13" rx="2"/><circle cx="9" cy="11.5" r="3.5"/><circle cx="17" cy="11.5" r="2.5"/><path d="M5 18v3h9v-3"/>',
 'hard-drive':'<rect x="5" y="3" width="14" height="18" rx="2"/><circle cx="12" cy="10" r="4"/><path d="m12 10 4 6M8 18h1m2 0h1"/>',
 plug:'<rect x="3" y="4" width="18" height="16" rx="2"/><circle cx="10" cy="12" r="5"/><path d="m9 9 2 3-2 3m9-7v3m0 3v2"/>',
 computer:'<rect x="5" y="2" width="14" height="20" rx="2"/><circle cx="12" cy="8" r="3"/><circle cx="12" cy="16" r="3"/>',
 fan:'<circle cx="12" cy="12" r="9"/><circle cx="12" cy="12" r="2"/><path d="M12 10c-6-8 7-8 2 1m0 1c8-6 8 7-1 2m-1 0c6 8-7 8-2-1m0-1c-8 6-8-7 1-2"/>',
 water:'<rect x="2" y="3" width="9" height="18" rx="2"/><path d="M5 6v12m3-12v12m3-9h4a4 4 0 0 1 4 4v1"/><circle cx="19" cy="17" r="3"/>',
 arrow:'<path d="M4 12h16m-6-6 6 6-6 6"/>',
 download:'<path d="M12 3v12m-5-5 5 5 5-5M4 16v5h16v-5"/>',
 search:'<circle cx="10" cy="10" r="6"/><path d="m15 15 6 6"/>',
 check:'<path d="m5 12 4 4L19 6"/>',
 shield:'<path d="m12 2 8 3v6c0 5-8 11-8 11S4 16 4 11V5z"/><path d="m8 11 3 3 5-5"/>'
 };
 return `<svg class="icon ${cls}" viewBox="0 0 24 24" fill="none" stroke="currentColor" stroke-width="1.6" stroke-linecap="round" stroke-linejoin="round" aria-hidden="true">${paths[name]||paths.computer}</svg>`;
};
