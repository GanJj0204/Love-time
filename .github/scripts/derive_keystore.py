#!/usr/bin/env python3
"""
사용자가 정한 암호문(LT_SIGNING_PASSPHRASE)에서 '항상 같은' 서명 키를 만든다.

- 같은 암호문 → 같은 RSA 키 → 같은 인증서 → 모든 빌드가 같은 서명 → 앱이 업데이트로 설치됨
- 키 파일을 저장하거나 옮길 필요가 없다. 암호문만 GitHub Secrets에 있으면 된다.
- 암호문은 scrypt(메모리 128MB)로 늘려 쓰므로 무작위 대입이 매우 느리다. 그래도 암호문은 길게(16자+) 정할 것.

사용: SEED=... python3 derive_keystore.py <출력.p12>
출력: 표준출력 첫 줄 = keystore 비밀번호, 둘째 줄 = 인증서 SHA-256 지문
"""
import datetime
import hashlib
import os
import sys

from cryptography import x509
from cryptography.hazmat.primitives import hashes
from cryptography.hazmat.primitives.asymmetric import rsa
from cryptography.hazmat.primitives.serialization import pkcs12, BestAvailableEncryption, Encoding
from cryptography.x509.oid import NameOID

SALT = b"LOVE-TIMER/android-signing/v1"


class Stream:
    """SHA-512 카운터 모드 결정적 바이트 스트림"""

    def __init__(self, key: bytes, label: str):
        self.key = key + label.encode()
        self.n = 0

    def take(self, nbytes: int) -> bytes:
        out = b""
        while len(out) < nbytes:
            out += hashlib.sha512(self.key + self.n.to_bytes(8, "big")).digest()
            self.n += 1
        return out[:nbytes]


SMALL_PRIMES = [p for p in range(3, 2000) if all(p % d for d in range(2, int(p ** 0.5) + 1))]


def is_probable_prime(n: int, s: Stream, rounds: int = 48) -> bool:
    if n < 2:
        return False
    for p in SMALL_PRIMES:
        if n % p == 0:
            return n == p
    d, r = n - 1, 0
    while d % 2 == 0:
        d //= 2
        r += 1
    for _ in range(rounds):
        a = 2 + int.from_bytes(s.take(64), "big") % (n - 3)
        x = pow(a, d, n)
        if x in (1, n - 1):
            continue
        for _ in range(r - 1):
            x = pow(x, 2, n)
            if x == n - 1:
                break
        else:
            return False
    return True


def gen_prime(bits: int, s: Stream, e: int) -> int:
    while True:
        c = int.from_bytes(s.take(bits // 8), "big")
        c |= (1 << (bits - 1)) | (1 << (bits - 2)) | 1
        if (c - 1) % e != 0 and is_probable_prime(c, s):
            return c


def main() -> None:
    seed = os.environ.get("SEED", "").strip()
    if len(seed) < 8:
        sys.exit("passphrase too short")
    out = sys.argv[1]

    master = hashlib.scrypt(seed.encode("utf-8"), salt=SALT, n=2 ** 17, r=8, p=1,
                            maxmem=256 * 1024 * 1024, dklen=64)
    e = 65537
    p = gen_prime(1536, Stream(master, "p"), e)
    q = gen_prime(1536, Stream(master, "q"), e)
    if p < q:
        p, q = q, p
    n = p * q
    d = pow(e, -1, (p - 1) * (q - 1))
    key = rsa.RSAPrivateNumbers(
        p=p, q=q, d=d,
        dmp1=rsa.rsa_crt_dmp1(d, p), dmq1=rsa.rsa_crt_dmq1(d, q), iqmp=rsa.rsa_crt_iqmp(p, q),
        public_numbers=rsa.RSAPublicNumbers(e, n),
    ).private_key()

    name = x509.Name([
        x509.NameAttribute(NameOID.COMMON_NAME, "LOVE TIMER"),
        x509.NameAttribute(NameOID.ORGANIZATION_NAME, "LOVE TIMER"),
    ])
    serial = int.from_bytes(Stream(master, "serial").take(16), "big") >> 2
    tz = datetime.timezone.utc
    # RSA PKCS#1 v1.5 서명은 결정적이므로 인증서 바이트가 매번 동일하다
    cert = (
        x509.CertificateBuilder()
        .subject_name(name).issuer_name(name)
        .public_key(key.public_key())
        .serial_number(serial)
        .not_valid_before(datetime.datetime(2026, 1, 1, tzinfo=tz))
        .not_valid_after(datetime.datetime(2125, 1, 1, tzinfo=tz))
        .sign(key, hashes.SHA256())
    )

    store_pw = hashlib.sha256(master + b"store").hexdigest()[:32]
    data = pkcs12.serialize_key_and_certificates(
        b"lovetimer", key, cert, None, BestAvailableEncryption(store_pw.encode())
    )
    with open(out, "wb") as f:
        f.write(data)
    print(store_pw)
    print(hashlib.sha256(cert.public_bytes(Encoding.DER)).hexdigest())


if __name__ == "__main__":
    main()
