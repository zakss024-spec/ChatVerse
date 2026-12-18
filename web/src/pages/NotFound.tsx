import { Link } from "../router";
import { PageHero } from "./common";
export default function NotFound() {
  return (
    <div className="page">
      <PageHero k="404" title="Halaman tidak ada" lead="Alamat ini tidak ada di situs. Mungkin salah ketik, atau halamannya sudah pindah.">
        <p style={{ marginTop: 28 }}><Link to="/" className="link">Ke beranda</Link></p>
      </PageHero>
    </div>
  );
}
