"""Synthesize the mono Machinera sound set from oscillators and filtered noise.

Uses ffmpeg (libvorbis) when available, falling back to a self-contained pure-Python
Vorbis I mono Ogg encoder so 22050 Hz mono Ogg Vorbis files can always be generated.
"""
import argparse
import array
import hashlib
import json
import math
import os
import random
import shutil
import struct
import subprocess
from pathlib import Path

ROOT = Path(__file__).resolve().parents[2]
RATE = 22050
TAU = math.tau
SABER_VOICES = {
    # Duration, start frequency, end frequency, and relative amplitude.
    'idle': (.18, 225, 180, .65),
    'power_up': (.24, 300, 620, 1.0),
    'swing1': (.19, 505, 240, .88),
    'swing2': (.21, 465, 205, .88),
    'swing3': (.20, 540, 270, .88),
}


def saber_cue(voice, rng):
    seconds, start, end, gain = SABER_VOICES[voice]
    samples = array.array('h')
    air = 0.0
    for index in range(round(seconds * RATE)):
        t = index / RATE
        fraction = t / seconds
        phase = TAU * t * (start + (end - start) * fraction / 2)
        air += .11 * (rng.uniform(-1, 1) - air)
        attack = math.sin(math.pi / 2 * min(1, t / .024)) ** 2
        tail = (1 - fraction) ** 1.6
        tone = .080 * math.sin(phase) + .017 * math.sin(phase * 2)
        samples.append(round(32767 * gain * attack * tail * (tone + .065 * air)))
    return samples.tobytes()


def flamethrower_cue(rng):
    """Pressurized gas-jet flame roar: turbulent low rumble + roaring mid-band flame rush."""
    seconds = 0.44
    count = round(seconds * RATE)
    samples = array.array('h')
    low = 0.0
    mid = 0.0
    flutter = 0.0
    for index in range(count):
        t = index / RATE
        fraction = index / count
        noise = rng.uniform(-1.0, 1.0)
        low += 0.032 * (noise - low)
        mid += 0.19 * (noise - mid)
        band = mid - low
        flutter += 0.006 * (rng.uniform(-1.0, 1.0) - flutter)
        roar_mod = 0.78 + 0.22 * math.sin(TAU * (11.0 * t + 1.8 * flutter))
        whoosh = 0.24 * math.sin(TAU * (68.0 + 34.0 * (1.0 - fraction)) * t)
        val = (1.35 * low + 0.62 * band + 0.14 * whoosh) * roar_mod
        attack = min(1.0, t / 0.025)
        release = min(1.0, (seconds - t) / 0.075)
        env = attack * release * (1.0 - 0.18 * fraction)
        samples.append(round(32767 * max(-0.82, min(0.82, val * env))))
    return samples.tobytes()


def chemical_sprayer_cue(rng):
    """High-pressure atomized chemical mist hiss: crisp high-pass nozzle rush + faint valve whistle."""
    seconds = 0.36
    count = round(seconds * RATE)
    samples = array.array('h')
    lp_slow = 0.0
    lp_mid = 0.0
    for index in range(count):
        t = index / RATE
        fraction = index / count
        noise = rng.uniform(-1.0, 1.0)
        lp_slow += 0.06 * (noise - lp_slow)
        lp_mid += 0.34 * (noise - lp_mid)
        hiss_hi = noise - lp_mid
        hiss_mid = lp_mid - lp_slow
        # High-pressure aerosol nozzle resonance (~1.9 kHz & 3.1 kHz subtle air jet)
        jet = 0.045 * math.sin(TAU * (1880.0 - 160.0 * fraction) * t) + 0.025 * math.sin(TAU * 3120.0 * t)
        # Brief pneumatic trigger click in first 12 ms
        valve = 0.26 * math.sin(TAU * 520.0 * t) * math.exp(-210.0 * t)
        shimmer = 0.86 + 0.14 * math.sin(TAU * 23.0 * t)
        val = (0.52 * hiss_hi + 0.46 * hiss_mid + jet) * shimmer + valve
        attack = min(1.0, t / 0.014)
        release = min(1.0, (seconds - t) / 0.065)
        env = attack * release * (1.0 - 0.12 * fraction)
        samples.append(round(32767 * max(-0.82, min(0.82, val * env))))
    return samples.tobytes()


def sound(event):
    seed = int.from_bytes(hashlib.sha256(event.encode()).digest()[:8], 'little')
    rng = random.Random(seed)
    if event.startswith('item.nanosaber.'):
        return saber_cue(event.rsplit('.', 1)[1], rng)
    if event == 'item.flamethrower.spray':
        return flamethrower_cue(rng)
    if event == 'item.chemical_sprayer.spray':
        return chemical_sprayer_cue(rng)
    running = event.endswith(('.loop', '.operate', '.idle', '.charge'))
    laser = '.laser.' in event or 'teleporter' in event
    air = any(name in event for name in ('wind', 'geothermal', 'water', 'furnace'))
    hammer = any(name in event for name in ('compressor', 'miner', 'macerator', 'recycler', 'chainsaw','drill'))
    impact = any(name in event for name in ('explode','overload','wrench','crowbar','cutter'))
    seconds = 2.4 if running else (1.5 if 'explode' in event else .34 + .3*rng.random())
    count = round(seconds * RATE)
    frequency = round((45 + seed % 49) * seconds) / seconds
    rotor = (3 + seed % 8) / seconds
    samples = array.array('h')
    filtered = 0.0
    flutter = 0.0
    for index in range(count):
        t = index / RATE
        fraction = index / count
        noise = rng.uniform(-1, 1)
        filtered += .063*(noise-filtered)
        flutter += .008*(filtered-flutter)
        phase = TAU*frequency*t
        if laser:
            glide = t * (580 + seed%350) * (1-.36*fraction if 'power_up' not in event else .65+.42*fraction)
            value = .35*math.sin(TAU*glide + 1.4*math.sin(phase)) + filtered*.35
        elif impact:
            resonance = .29*math.sin(phase)*math.exp(-5*t) + .18*math.sin(phase*2.5)*math.exp(-12*t)
            value = resonance + .95*filtered*math.exp(-3*t) + .41*noise*math.exp(-45*t)
        elif air:
            value = .7*filtered + .48*flutter + .1*math.sin(phase) + .06*math.sin(2*phase)
            value *= .78+.2*math.sin(TAU*t/seconds)
        else:
            gear = .22*math.sin(phase) + .10*math.sin(phase*2) + .07*math.sin(phase*4 + .5*math.sin(TAU*rotor*t))
            pad = math.exp(-10*((t*rotor)%1)) if hammer else .35
            value = gear*(.69+.30*math.cos(TAU*rotor*t)) + (.44+.55*pad)*filtered + .10*noise*pad
        if running:
            envelope = min(1, t/.017, (seconds-t)/.018)
        else:
            envelope = min(1, t/.009)*math.exp(-2.6*fraction)*min(1, (seconds-t)/.05)
        samples.append(round(32767*max(-.85,min(.85,value*envelope))))
    return samples.tobytes()


# Standard Vorbis I Floor 1 inverse dB lookup table (256 entries, Vorbis I spec 9.2.5).
_FLOOR1_FROMDB = (
    1.0649863e-07, 1.1341951e-07, 1.2079015e-07, 1.2863978e-07,
    1.3699951e-07, 1.4590251e-07, 1.5538408e-07, 1.6548181e-07,
    1.7623575e-07, 1.8768855e-07, 1.9988561e-07, 2.1287530e-07,
    2.2670913e-07, 2.4144197e-07, 2.5713223e-07, 2.7384213e-07,
    2.9163793e-07, 3.1059021e-07, 3.3077411e-07, 3.5226968e-07,
    3.7516214e-07, 3.9954229e-07, 4.2550680e-07, 4.5315863e-07,
    4.8260743e-07, 5.1396998e-07, 5.4737065e-07, 5.8294187e-07,
    6.2082472e-07, 6.6116941e-07, 7.0413592e-07, 7.4989464e-07,
    7.9862701e-07, 8.5052630e-07, 9.0579828e-07, 9.6466216e-07,
    1.0273513e-06, 1.0941144e-06, 1.1652161e-06, 1.2409384e-06,
    1.3215816e-06, 1.4074654e-06, 1.4989305e-06, 1.5963394e-06,
    1.7000785e-06, 1.8105592e-06, 1.9282195e-06, 2.0535261e-06,
    2.1869758e-06, 2.3290978e-06, 2.4804557e-06, 2.6416497e-06,
    2.8133190e-06, 2.9961443e-06, 3.1908506e-06, 3.3982101e-06,
    3.6190449e-06, 3.8542308e-06, 4.1047004e-06, 4.3714470e-06,
    4.6555282e-06, 4.9580707e-06, 5.2802740e-06, 5.6234160e-06,
    5.9888572e-06, 6.3780469e-06, 6.7925283e-06, 7.2339451e-06,
    7.7040476e-06, 8.2047000e-06, 8.7378876e-06, 9.3057248e-06,
    9.9104632e-06, 1.0554501e-05, 1.1240392e-05, 1.1970856e-05,
    1.2748789e-05, 1.3577278e-05, 1.4459606e-05, 1.5399272e-05,
    1.6400004e-05, 1.7465768e-05, 1.8600792e-05, 1.9809576e-05,
    2.1096914e-05, 2.2467911e-05, 2.3928002e-05, 2.5482978e-05,
    2.7139006e-05, 2.8902651e-05, 3.0780908e-05, 3.2781225e-05,
    3.4911534e-05, 3.7180282e-05, 3.9596466e-05, 4.2169667e-05,
    4.4910090e-05, 4.7828601e-05, 5.0936773e-05, 5.4246931e-05,
    5.7772202e-05, 6.1526565e-05, 6.5524908e-05, 6.9783085e-05,
    7.4317983e-05, 7.9147585e-05, 8.4291040e-05, 8.9768747e-05,
    9.5602426e-05, 1.0181521e-04, 1.0843174e-04, 1.1547824e-04,
    1.2298267e-04, 1.3097477e-04, 1.3948625e-04, 1.4855085e-04,
    1.5820453e-04, 1.6848555e-04, 1.7943469e-04, 1.9109536e-04,
    2.0351382e-04, 2.1673929e-04, 2.3082423e-04, 2.4582449e-04,
    2.6179955e-04, 2.7881276e-04, 2.9693158e-04, 3.1622787e-04,
    3.3677814e-04, 3.5866388e-04, 3.8197188e-04, 4.0679456e-04,
    4.3323036e-04, 4.6138411e-04, 4.9136745e-04, 5.2329927e-04,
    5.5730621e-04, 5.9352311e-04, 6.3209358e-04, 6.7317058e-04,
    7.1691700e-04, 7.6350630e-04, 8.1312324e-04, 8.6596457e-04,
    9.2223983e-04, 9.8217216e-04, 1.0459992e-03, 1.1139742e-03,
    1.1863665e-03, 1.2634633e-03, 1.3455702e-03, 1.4330129e-03,
    1.5261382e-03, 1.6253153e-03, 1.7309374e-03, 1.8434235e-03,
    1.9632195e-03, 2.0908006e-03, 2.2266726e-03, 2.3713743e-03,
    2.5254795e-03, 2.6895994e-03, 2.8643847e-03, 3.0505286e-03,
    3.2487691e-03, 3.4598925e-03, 3.6847358e-03, 3.9241906e-03,
    4.1792066e-03, 4.4507950e-03, 4.7400328e-03, 5.0480668e-03,
    5.3761186e-03, 5.7254891e-03, 6.0975636e-03, 6.4938176e-03,
    6.9158225e-03, 7.3652516e-03, 7.8438871e-03, 8.3536271e-03,
    8.8964928e-03, 9.4746370e-03, 1.0090352e-02, 1.0746080e-02,
    1.1444421e-02, 1.2188144e-02, 1.2980198e-02, 1.3823725e-02,
    1.4722068e-02, 1.5678791e-02, 1.6697687e-02, 1.7782797e-02,
    1.8938423e-02, 2.0169149e-02, 2.1479854e-02, 2.2875735e-02,
    2.4362330e-02, 2.5945531e-02, 2.7631618e-02, 2.9427276e-02,
    3.1339626e-02, 3.3376252e-02, 3.5545228e-02, 3.7855157e-02,
    4.0315199e-02, 4.2935108e-02, 4.5725273e-02, 4.8696758e-02,
    5.1861348e-02, 5.5231591e-02, 5.8820850e-02, 6.2643361e-02,
    6.6714279e-02, 7.1049749e-02, 7.5666962e-02, 8.0584227e-02,
    8.5821044e-02, 9.1398179e-02, 9.7337747e-02, 1.0366330e-01,
    1.1039993e-01, 1.1757434e-01, 1.2521498e-01, 1.3335215e-01,
    1.4201813e-01, 1.5124727e-01, 1.6107617e-01, 1.7154380e-01,
    1.8269168e-01, 1.9456402e-01, 2.0720788e-01, 2.2067342e-01,
    2.3501402e-01, 2.5028656e-01, 2.6655159e-01, 2.8387361e-01,
    3.0232132e-01, 3.2196786e-01, 3.4289114e-01, 3.6517414e-01,
    3.8890521e-01, 4.1417847e-01, 4.4109412e-01, 4.6975890e-01,
    5.0028648e-01, 5.3279791e-01, 5.6742212e-01, 6.0429640e-01,
    6.4356699e-01, 6.8538959e-01, 7.2993007e-01, 7.7736504e-01,
    8.2788260e-01, 8.8168307e-01, 9.3897980e-01, 1.0000000e+00,
)


class _BitWriter:
    def __init__(self):
        self.buf = bytearray()
        self.acc = 0
        self.bits = 0

    def write(self, value, count):
        if count <= 0:
            return
        self.acc |= (value & ((1 << count) - 1)) << self.bits
        self.bits += count
        while self.bits >= 8:
            self.buf.append(self.acc & 0xFF)
            self.acc >>= 8
            self.bits -= 8

    def finish(self):
        if self.bits > 0:
            self.buf.append(self.acc & 0xFF)
            self.acc = 0
            self.bits = 0
        return bytes(self.buf)


def _vorbis_float32_pack(val):
    if val == 0.0:
        return 0
    sign = 0x80000000 if val < 0 else 0
    val = abs(val)
    exp = int(math.floor(math.log(val, 2.0))) - 20
    mant = int(round(math.ldexp(val, -exp)))
    while mant >= (1 << 21):
        mant >>= 1
        exp += 1
    while mant < (1 << 20) and exp > -788:
        mant <<= 1
        exp -= 1
    return sign | ((exp + 788) << 21) | (mant & 0x1FFFFF)


def _vorbis_float32_unpack(packed):
    mant = packed & 0x1FFFFF
    if packed & 0x80000000:
        mant = -mant
    return math.ldexp(float(mant), ((packed & 0x7FE00000) >> 21) - 788)


def _ogg_crc(data):
    crc = 0
    for b in data:
        crc ^= b << 24
        for _ in range(8):
            crc = (((crc << 1) ^ 0x04C11DB7) if (crc & 0x80000000) else (crc << 1)) & 0xFFFFFFFF
    return crc


def _ogg_page(packets, header_type, granule, serial, seq):
    lacing = bytearray()
    body = bytearray()
    for pkt in packets:
        rem = len(pkt)
        while rem >= 255:
            lacing.append(255)
            rem -= 255
        lacing.append(rem)
        body.extend(pkt)
    header = bytearray(struct.pack('<4sBBqIIIB', b'OggS', 0, header_type, granule, serial, seq, 0, len(lacing)))
    page = header + lacing + body
    struct.pack_into('<I', page, 22, _ogg_crc(page))
    return bytes(page)


def encode_mono_ogg_vorbis(pcm_s16le, sample_rate=RATE, serial=0x4D484552):
    """Pure-Python Vorbis I mono Ogg encoder (blocksize 256, full-Nyquist Floor 1 + 8-bit residue)."""
    n = 256
    half = n // 2
    raw = array.array('h')
    raw.frombytes(pcm_s16le)
    num_samples = len(raw)
    samples = [s / 32768.0 for s in raw]

    win = [math.sin(0.5 * math.pi * (math.sin(math.pi * (i + 0.5) / n) ** 2)) for i in range(n)]
    mdct_cos = [
        [math.cos((2.0 * math.pi / n) * (idx + 0.5 + n / 4.0) * (k + 0.5)) for idx in range(n)]
        for k in range(half)
    ]

    id_hdr = struct.pack('<B6sIBIiiiBB', 1, b'vorbis', 0, 1, sample_rate, 0, 0, 0, 0x88, 1)
    vendor = b'Machinera Vorbis I'
    cmt_hdr = b'\x03vorbis' + struct.pack('<I', len(vendor)) + vendor + struct.pack('<I', 0) + b'\x01'

    p_min = _vorbis_float32_pack(-2.0)
    p_delta = _vorbis_float32_pack(4.0 / 255.0)
    u_min = _vorbis_float32_unpack(p_min)
    u_delta = _vorbis_float32_unpack(p_delta)
    rev8 = [int(f'{i:08b}'[::-1], 2) for i in range(256)]

    sw = _BitWriter()
    sw.write(5, 8)
    for b in b'vorbis':
        sw.write(b, 8)
    sw.write(1, 8)  # 2 codebooks
    # Codebook 0: 1-bit classbook
    sw.write(0x564342, 24)
    sw.write(1, 16)
    sw.write(2, 24)
    sw.write(0, 1)
    sw.write(0, 1)
    sw.write(0, 5)
    sw.write(0, 5)
    sw.write(0, 4)
    # Codebook 1: 8-bit uniform scalar residue codebook
    sw.write(0x564342, 24)
    sw.write(1, 16)
    sw.write(256, 24)
    sw.write(1, 1)
    sw.write(7, 5)
    sw.write(256, 9)
    sw.write(1, 4)
    sw.write(p_min, 32)
    sw.write(p_delta, 32)
    sw.write(7, 4)
    sw.write(0, 1)
    for i in range(256):
        sw.write(i, 8)
    # Time transforms, Floor 1 (0 partitions, X=[0, 128]), Residue 1, Mapping 0, Mode 0
    sw.write(0, 6); sw.write(0, 16)
    sw.write(0, 6); sw.write(1, 16); sw.write(0, 5); sw.write(0, 2); sw.write(7, 4)
    sw.write(0, 6); sw.write(1, 16); sw.write(0, 24); sw.write(half, 24); sw.write(half - 1, 24)
    sw.write(0, 6); sw.write(0, 8); sw.write(1, 3); sw.write(0, 1); sw.write(1, 8)
    sw.write(0, 6); sw.write(0, 16); sw.write(0, 1); sw.write(0, 1); sw.write(0, 2)
    sw.write(0, 8); sw.write(0, 8); sw.write(0, 8)
    sw.write(0, 6); sw.write(0, 1); sw.write(0, 16); sw.write(0, 16); sw.write(0, 8)
    sw.write(1, 1)
    setup_hdr = sw.finish()

    padded = [0.0] * half + samples + [0.0] * (n + half)
    num_frames = (num_samples + half - 1) // half + 1
    packets = []
    scale = 4.0 / n
    for frame in range(num_frames):
        offset = frame * half
        block = [padded[offset + i] * win[i] for i in range(n)]
        coeffs = [scale * sum(block[i] * mdct_cos[k][i] for i in range(n)) for k in range(half)]
        peak = max((abs(c) for c in coeffs), default=0.0)
        bw = _BitWriter()
        bw.write(0, 1)
        if peak < 1e-7:
            bw.write(0, 1)
        else:
            target = peak / 1.98
            y_idx = 255
            for idx, val in enumerate(_FLOOR1_FROMDB):
                if val >= target:
                    y_idx = idx
                    break
            inv_floor = 1.0 / _FLOOR1_FROMDB[y_idx]
            bw.write(1, 1)
            bw.write(y_idx, 8)
            bw.write(y_idx, 8)
            bw.write(0, 1)
            for c in coeffs:
                q = int(round((c * inv_floor - u_min) / u_delta))
                bw.write(rev8[0 if q < 0 else (255 if q > 255 else q)], 8)
        packets.append(bw.finish())

    out = bytearray()
    seq = 0
    out.extend(_ogg_page([id_hdr], 0x02, 0, serial, seq)); seq += 1
    out.extend(_ogg_page([cmt_hdr, setup_hdr], 0x00, 0, serial, seq)); seq += 1
    produced = 0
    for i in range(0, len(packets), 16):
        chunk = packets[i:i + 16]
        is_last = (i + 16 >= len(packets))
        for k in range(len(chunk)):
            if i + k > 0:
                produced += half
        granule = num_samples if is_last else min(num_samples, produced)
        out.extend(_ogg_page(chunk, 0x04 if is_last else 0x00, granule, serial, seq))
        seq += 1
    return bytes(out)


def _has_ffmpeg_libvorbis(ffmpeg_bin):
    if not shutil.which(ffmpeg_bin):
        return False
    try:
        res = subprocess.run([ffmpeg_bin, '-hide_banner', '-encoders'],
                             capture_output=True, text=True, check=False)
        return res.returncode == 0 and 'libvorbis' in res.stdout
    except OSError:
        return False


def main():
    parser = argparse.ArgumentParser(description=__doc__)
    parser.add_argument('--saber-only', action='store_true',
                        help='Update the nano saber clips without touching other assets')
    parser.add_argument('--only', action='append', default=[],
                        help='Only synthesize specific event name(s), while still refreshing sounds.json')
    args = parser.parse_args()
    only = set(args.only)
    ffmpeg_bin = os.environ.get('FFMPEG', 'ffmpeg')
    use_ffmpeg = _has_ffmpeg_libvorbis(ffmpeg_bin)
    definitions = {}
    for event in (ROOT/'spec/registry/sounds.txt').read_text().splitlines():
        if not event.strip():
            continue
        key = event.replace('.', '/')
        definitions[event]={'sounds':['mhera:'+key],'subtitle':'subtitles.mhera.'+event}
        saber = event.startswith('item.nanosaber.')
        if args.saber_only and not saber:
            continue
        if only and event not in only:
            continue
        dest = ROOT/'assets/mhera/sounds'/f'{key}.ogg'
        dest.parent.mkdir(parents=True,exist_ok=True)
        pcm = sound(event)
        if use_ffmpeg:
            subprocess.run([ffmpeg_bin,'-nostdin','-hide_banner','-loglevel','error','-y','-f','s16le',
                            '-ar',str(RATE),'-ac','1','-i','pipe:0','-c:a','libvorbis','-q:a','3',
                            *(['-fflags', '+bitexact'] if (saber or only) else []), str(dest)],
                           input=pcm,check=True)
        else:
            serial = int.from_bytes(hashlib.sha256(event.encode()).digest()[:4], 'little')
            dest.write_bytes(encode_mono_ogg_vorbis(pcm, RATE, serial=serial))
    if not args.saber_only:
        (ROOT/'assets/mhera/sounds.json').write_text(
            json.dumps(definitions, indent=2, sort_keys=True) + '\n')


if __name__=='__main__':
    main()
