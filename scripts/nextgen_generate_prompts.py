#!/usr/bin/env python3
"""Generate app/src/main/assets/prompts.json — exactly 200 direct-action prompts.

Categories
  Cartoons        50  (3D Pixar-style, Anime, Stylized 2D, Claymation, Comic ink, ...)
  Gemini Video Gen 50  (Veo / Gemini / Flow optimised, single continuous shot)
  Social Media   100  (8 occasion sub-categories, direct "edit my clip" instructions)
"""
import json, pathlib, itertools

OUT = pathlib.Path("app/src/main/assets/prompts.json")

# --------------------------------------------------------------------------- #
# 1. CARTOONS — 50 hand-written subject/action beats, style + camera rotated.
# --------------------------------------------------------------------------- #
CARTOON_STYLES = [
    "3D Pixar-style animation", "hand-drawn anime", "stylized 2D cartoon",
    "claymation stop-motion", "comic-book ink and halftone", "watercolor storybook",
    "paper-cut stop motion", "chibi sticker animation", "cyberpunk anime",
    "retro Saturday-morning cartoon",
]
CARTOON_BEATS = [
    "a tiny fox courier sprinting across a neon rooftop with a glowing parcel",
    "a young astronaut girl fixing a sputtering robot on a moon crater",
    "a sleepy dragon barista pouring latte art that turns into tiny clouds",
    "two street-kid detectives chasing a runaway kite through a rainy market",
    "a shy octopus opening a ramen stall under a coral reef",
    "a paper-boat captain sailing a storm made of folded newspaper",
    "a clockwork owl delivering letters across a foggy Victorian town",
    "a skateboard raccoon grinding a rainbow rail above a candy city",
    "a little witch whose hat keeps hatching baby stars",
    "a snow globe village where every snowflake is a tiny skier",
    "a robot gardener teaching sunflowers to dance in zero gravity",
    "a cat knight polishing a sword made of moonlight",
    "a bubble-wrap dragon sleeping on a pile of lost socks",
    "a kid inventor launching a cardboard rocket from a backyard treehouse",
    "a jellyfish orchestra tuning their bells before a deep-sea concert",
    "a fox and a hedgehog sharing one umbrella in a thunderstorm",
    "a tiny chef mouse flipping pancakes over a volcano grill",
    "a ghost librarian shushing a haunted typewriter",
    "a penguin mailman sliding down an ice-slide into a igloo post office",
    "a young cloud shepherd herding storm clouds with a kite string",
    "a snail taxi driver racing a snail race through a mushroom tunnel",
    "a girl whose shadow paints murals on every wall she passes",
    "a bear beekeeper trading honey for a jar of fireflies",
    "a paper airplane squadron dogfighting over a school notebook",
    "a mermaid mechanic welding a submarine out of seashells",
    "a boy and his robot dog building a blanket fort that becomes a castle",
    "a firefly lantern maker lighting a whole valley at dusk",
    "a panda tea master pouring a waterfall of tea into tiny cups",
    "a mouse astronaut planting a flag on a cheese moon",
    "a girl surfing a giant book through a library storm",
    "a snowman detective melting clues out of a frozen fountain",
    "a fox tailor sewing a coat out of autumn leaves",
    "a tiny knight jousting a windmill with a toothpick lance",
    "a whale taxi carrying a school of fish to music class",
    "a kid weather reporter standing inside a living tornado",
    "a cat burglar stealing the moon and hiding it in a fishbowl",
    "a girl growing a beanstalk elevator to visit a cloud postman",
    "a robot band playing a junkyard drum kit made of pots and pans",
    "a hedgehog barber giving a lion a mane trim with leaf clippers",
    "a boy racing his paper boat down a gutter river in the rain",
    "a ghost chef cooking glowing soup for a haunted dinner party",
    "a girl teaching a baby dragon to breathe bubbles instead of fire",
    "a snail mail carrier crossing a desert of sugar cubes",
    "a fox astronomer mapping constellations on a chalkboard sky",
    "a kid superhero whose cape is a laundry line full of socks",
    "a penguin ice sculptor carving a palace for a walrus king",
    "a girl and her kite competing in a cloud marathon",
    "a robot gardener pruning a tree that grows light bulbs",
    "a mouse detective dusting a cookie jar for crumbs",
    "a young wizard whose spells only turn things into snacks",
]
CAMERAS = [
    "slow dolly-in on the character", "gentle orbit around the action",
    "low-angle hero shot with a slow push", "tracking shot following the motion",
    "wide establishing shot that settles into a medium", "over-the-shoulder follow",
    "top-down crane shot descending", "handheld-style drift with soft parallax",
]
LIGHTING = [
    "warm golden-hour rim light", "cool moonlit blue with soft practical glows",
    "bright pastel daylight with soft shadows", "moody teal-and-orange cinematic light",
    "soft studio light with gentle bloom", "dusk purple with neon accents",
]
MOODS = [
    "playful and full of wonder", "cozy and heartwarming", "mischievous and energetic",
    "quietly magical", "epic but friendly", "nostalgic and gentle",
]

cartoon_prompts = []
for i, beat in enumerate(CARTOON_BEATS):
    style = CARTOON_STYLES[i % len(CARTOON_STYLES)]
    camera = CAMERAS[(i * 3) % len(CAMERAS)]
    light = LIGHTING[(i * 5) % len(LIGHTING)]
    mood = MOODS[(i * 2) % len(MOODS)]
    prompt = (
        f"Create an 8-second vertical 9:16 video. Style: {style}. Scene: {beat}. "
        f"Use a {camera}, {light}, and a {mood} tone. "
        f"Keep the character design consistent frame to frame, animate with smooth 24 fps motion, "
        f"expressive faces and readable silhouettes. No text, no captions, no watermark, no logos."
    )
    cartoon_prompts.append({
        "id": f"cartoon_{i+1:03d}",
        "category": "Cartoons",
        "subcategory": style,
        "title": f"{style.title()} · " + " ".join(beat.split()[:3]).title(),
        "aspectRatio": "9:16",
        "durationSeconds": 8,
        "prompt": prompt,
        "tools": ["gemini", "veo", "kling", "runway"],
    })

# --------------------------------------------------------------------------- #
# 2. GEMINI / VEO VIDEO GEN — 50 cinematic single-shot prompts.
# --------------------------------------------------------------------------- #
GEMINI_SCENES = [
    "a glass prism splitting morning sunlight into ribbons of colour across a dark studio table",
    "a neon-lit rain alley in a futuristic city, reflections rippling in puddles",
    "a slow-motion macro of ink blooming in water, lit from behind like stained glass",
    "a lone lighthouse beam sweeping across a stormy sea at blue hour",
    "a hot-air balloon fleet drifting over terraced rice fields at sunrise",
    "a chrome robot hand assembling a mechanical flower petal by petal",
    "an astronaut floating past a shattered satellite, Earth glowing behind",
    "a desert highway at dusk with heat shimmer and a single vintage car",
    "a crystal cave where light refracts into moving rainbow caustics",
    "a chef torching a dessert, caramel bubbles catching the flame",
    "a subway train arriving in a burst of steam and motion blur",
    "a hummingbird hovering beside a glass of water, wings in ultra slow motion",
    "a snowy pine forest with volumetric god rays through falling snow",
    "a fashion model turning under a ring light, fabric rippling in slow motion",
    "a coral reef at night with bioluminescent plankton swirling",
    "a vintage typewriter typing by itself in a dusty sunlit attic",
    "a motorcycle leaning through a mountain hairpin, spray of dust behind",
    "a potter's hands shaping wet clay on a spinning wheel, close macro",
    "a city skyline at midnight with drone light trails forming a spiral",
    "a violinist on a rooftop, bow catching the last orange light",
    "a deep-sea anglerfish lantern glowing in total darkness",
    "a skateboarder's POV rolling down a neon-lit empty parking garage",
    "a field of sunflowers turning in unison as a cloud shadow passes",
    "a glassblower shaping a molten orb, sparks orbiting the pipe",
    "a train window streaking past autumn forest, reflections layered",
    "a ballerina's pointe shoes on a wet stage, single spotlight, dust motes",
    "a futuristic greenhouse where plants grow inside floating glass spheres",
    "a campfire at night with embers rising into a star-filled sky",
    "a marble statue weeping real water in a sunlit museum hall",
    "a drone shot rising over a terracotta village at golden hour",
    "a watchmaker's loupe view of gears meshing in extreme macro",
    "a storm front rolling over a wheat field, light racing across it",
    "a koi pond in a temple garden, ripples catching lantern light",
    "a dancer in a warehouse, single shaft of light, dust in the air",
    "a futuristic kitchen where ingredients assemble themselves in mid-air",
    "a mountain lake perfectly mirroring a sunrise, then a single ripple",
    "a graffiti wall coming alive as paint drips upward",
    "a vintage cinema projector beam cutting through a smoky room",
    "a wolf running across a frozen lake at dawn, breath visible",
    "a rooftop garden in a dense city, laundry lines and string lights",
    "a glass elevator rising through a skyscraper atrium full of plants",
    "a pot of tea pouring in extreme slow motion, steam curling",
    "a neon sign flickering to life in a rainy Tokyo backstreet",
    "a hot spring in winter, steam drifting over snow-covered rocks",
    "a paper crane unfolding itself on a desk beside a cup of coffee",
    "a surfer carving a glassy wave at sunset, spray backlit",
    "a library where books float upward and open by themselves",
    "a lantern festival over a river, hundreds of lights drifting",
    "a macro of a soap bubble reflecting an entire city skyline",
    "a lighthouse keeper's window with rain streaking the glass",
]
GEMINI_LENS = [
    "shot on 35mm anamorphic, shallow depth of field, subtle film grain",
    "shot on 85mm macro, creamy bokeh, crisp specular highlights",
    "wide 24mm lens, deep focus, gentle lens breathing",
    "shot on 50mm, natural handheld micro-movement",
    "probe lens macro, ultra shallow focus, slow rack focus",
    "aerial drone lens, smooth gimbal move, high dynamic range",
]
GEMINI_MOTION = [
    "one continuous unbroken take, physically plausible motion",
    "single slow push-in with parallax between foreground and background",
    "gentle lateral tracking move, subject stays centred",
    "static locked-off frame with life happening inside it",
    "slow crane up revealing the full scene",
    "orbit move at constant speed around the subject",
]
gemini_prompts = []
for i, scene in enumerate(GEMINI_SCENES):
    lens = GEMINI_LENS[i % len(GEMINI_LENS)]
    motion = GEMINI_MOTION[(i * 2) % len(GEMINI_MOTION)]
    prompt = (
        f"Generate an 8-second vertical 9:16 video, {motion}. Scene: {scene}. "
        f"{lens}. Natural colour science, realistic light falloff, no cuts, no text overlays, "
        f"no watermark, no logos, no distorted hands or warped geometry."
    )
    gemini_prompts.append({
        "id": f"gemini_{i+1:03d}",
        "category": "Gemini Video Gen",
        "subcategory": "Veo / Gemini single shot",
        "title": f"{scene.split(',')[0][:44].title()}",
        "aspectRatio": "9:16",
        "durationSeconds": 8,
        "prompt": prompt,
        "tools": ["gemini", "veo", "flow"],
    })

# --------------------------------------------------------------------------- #
# 3. SOCIAL MEDIA — 100 direct "edit my clip" prompts across 8 occasions.
# --------------------------------------------------------------------------- #
SOCIAL_GROUPS = [
    ("Trending Insta Reels", 13, [
        "my vertical phone clip",
        "the clip I just shot on my phone",
        "my raw 9:16 footage",
        "the video I uploaded",
    ]),
    ("Birthday & Celebration", 12, [
        "my birthday party clip",
        "my celebration footage",
        "the cake-cutting video I uploaded",
        "my birthday reel clip",
    ]),
    ("Travel & Vlog", 13, [
        "my travel vlog clip",
        "the trip footage I uploaded",
        "my walking-and-talking vlog shot",
        "my holiday video",
    ]),
    ("Festivals & Desi Vibes", 13, [
        "my festival clip",
        "the Diwali / festive footage I uploaded",
        "my family celebration video",
        "my desi wedding / sangeet clip",
    ]),
    ("Fitness & Glow-Up", 12, [
        "my workout clip",
        "the gym footage I uploaded",
        "my transformation clip",
        "my running / training video",
    ]),
    ("Attitude / Shayari & Aesthetic", 13, [
        "my attitude clip",
        "the aesthetic footage I uploaded",
        "my slow-motion portrait clip",
        "my moody reel video",
    ]),
    ("Gaming & Montage", 12, [
        "my gameplay clip",
        "the gaming footage I uploaded",
        "my montage raw clip",
        "my mobile gaming recording",
    ]),
    ("Product & Promo", 12, [
        "my product clip",
        "the promo footage I uploaded",
        "my unboxing video",
        "my shop / brand clip",
    ]),
]

# Edit recipes: (effect stack, transition, pacing, text overlay, colour, audio cue)
RECIPES = [
    ("a speed-ramp that punches in on the beat and snaps back to normal", "whip-pan transitions on every cut",
     "hard cuts locked to the beat", "a bold kinetic caption of the hook line", "a punchy teal-and-orange grade",
     "an upbeat trending audio bed with a clean drop"),
    ("a slow-motion ramp into real time on the key moment", "zoom-blur transitions between beats",
     "three quick cuts then one long hold", "a minimal lower-third title", "a warm filmic grade with soft halation",
     "a lo-fi beat with a soft vinyl crackle"),
    ("a beat-synced flash cut on every downbeat", "flash-cut transitions",
     "fast montage pacing, 0.4 s per shot", "a big centred hook text that scales in", "a high-contrast neon grade",
     "a bass-heavy trending sound"),
    ("a smooth gimbal-style stabilise plus a subtle parallax push", "cross-dissolve transitions",
     "calm pacing with one slow reveal", "a clean serif caption", "a muted pastel grade",
     "an ambient pad with a gentle piano motif"),
    ("a glitch-slice effect on the transition frames only", "glitch-slice transitions",
     "stutter cuts on the snare", "a glitchy RGB-split title", "a cyberpunk magenta-cyan grade",
     "a phonk / drift beat"),
    ("a light-leak overlay that blooms on the brightest frame", "light-leak transitions",
     "dreamy pacing with soft dissolves", "a handwritten-style caption", "a faded matte grade with lifted blacks",
     "a dreamy synthwave track"),
    ("a film-burn overlay on the last half second", "film-burn transitions",
     "one continuous take with a slow zoom", "a small timestamp-style label", "a 16mm grain grade",
     "a nostalgic indie track"),
    ("a radial blur burst on the impact frame", "radial-blur zoom transitions",
     "impact cuts on every hit", "a bold all-caps title with a shake", "a crushed-black contrast grade",
     "a trap beat with heavy 808s"),
    ("a subtle handheld shake plus a punch-in on the reveal", "whip-pan transitions",
     "quick hook in the first second, then steady", "a two-line hook caption", "a crisp clean grade with bright skin tones",
     "a trending pop sound with a clean vocal chop"),
    ("a slow push-in with a vignette that closes on the subject", "morph transitions",
     "one shot, no cuts, 6 seconds", "a single elegant title card", "a moody teal grade",
     "a cinematic riser into a soft drop"),
    ("a chromatic-aberration pulse on the beat", "glitch-slice transitions",
     "double-time cuts for 2 seconds then a freeze", "a sticker-style emoji caption", "a saturated candy grade",
     "a hyperpop / sped-up sound"),
    ("a speed ramp from 0.3x to 2x across the clip", "zoom-blur transitions",
     "ramp pacing that accelerates to the end", "a progress-bar style caption", "a high-key bright grade",
     "an energetic drum-and-bass loop"),
    ("a film-grain and halation pass over the whole clip", "cross-dissolve transitions",
     "slow, breathing pacing", "a poetic one-line overlay", "a warm Kodak-style grade",
     "a soft acoustic guitar loop"),
]

GROUP_FLAVOUR = {
    "Trending Insta Reels": "Make it feel like a trending Instagram Reel that stops the scroll in the first second.",
    "Birthday & Celebration": "Make it feel like a warm birthday celebration reel worth sharing with family.",
    "Travel & Vlog": "Make it feel like a cinematic travel vlog that makes people want to book the trip.",
    "Festivals & Desi Vibes": "Give it a festive desi vibe with diyas, marigold warmth and family energy.",
    "Fitness & Glow-Up": "Make it feel like a high-energy fitness glow-up reel with a clear before/after payoff.",
    "Attitude / Shayari & Aesthetic": "Give it an attitude / shayari aesthetic with moody, confident framing.",
    "Gaming & Montage": "Make it feel like a competitive gaming montage with clean, readable action.",
    "Product & Promo": "Make it feel like a scroll-stopping product promo that shows the item clearly and sells the benefit.",
}

social_prompts = []
counter = 0
for group_name, count, subjects in SOCIAL_GROUPS:
    for j in range(count):
        counter += 1
        subject = subjects[j % len(subjects)]
        effect, transition, pacing, text, colour, audio = RECIPES[(counter + j) % len(RECIPES)]
        flavour = GROUP_FLAVOUR[group_name]
        prompt = (
            f"Take {subject} and edit it into a finished vertical video. {flavour} "
            f"Apply {effect}; use {transition}; cut with {pacing}. "
            f"Add {text}, grade it with {colour}, and lay {audio} underneath, ducked under any voice. "
            f"Keep the subject sharp and centred inside a 9:16 1080x1920 frame, stabilise handheld shake, "
            f"and export a ready-to-post MP4 with no watermark and no leftover raw audio."
        )
        social_prompts.append({
            "id": f"social_{counter:03d}",
            "category": "Social Media",
            "subcategory": group_name,
            "title": f"{group_name} · {subject.replace('my ', '').replace('the ', '').title()[:34]}",
            "aspectRatio": "9:16",
            "durationSeconds": 15,
            "prompt": prompt,
            "tools": ["gemini", "chatgpt", "kling", "runway", "pika", "hailuo"],
        })

all_prompts = cartoon_prompts + gemini_prompts + social_prompts
assert len(cartoon_prompts) == 50, len(cartoon_prompts)
assert len(gemini_prompts) == 50, len(gemini_prompts)
assert len(social_prompts) == 100, len(social_prompts)
assert len(all_prompts) == 200
assert len({p["id"] for p in all_prompts}) == 200
assert len({p["prompt"] for p in all_prompts}) == 200, "duplicate prompt text"

categories = []
for name in ["Cartoons", "Gemini Video Gen", "Social Media"]:
    items = [p for p in all_prompts if p["category"] == name]
    categories.append({"category": name, "prompts": items})

OUT.write_text(json.dumps({"version": 3, "categories": categories}, indent=2, ensure_ascii=False))
print("wrote", OUT, "with", len(all_prompts), "prompts")
for c in categories:
    subs = {}
    for p in c["prompts"]:
        subs[p["subcategory"]] = subs.get(p["subcategory"], 0) + 1
    print(f"  {c['category']}: {len(c['prompts'])} prompts, {len(subs)} sub-categories")
    if c["category"] == "Social Media":
        for k, v in subs.items():
            print(f"      {k}: {v}")