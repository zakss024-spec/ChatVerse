import { Link } from "../router";
import { PageHero, Sec } from "./common";

export default function Undangan({ code }: { code: string }) {
  return (
    <div className="page">
      <PageHero k="undangan" title="Kamu diundang ke ChatVerse" lead="Seseorang mengirim link undangan. Buka lewat aplikasi ChatVerse untuk menerimanya.">
        <p style={{ marginTop: 28 }}>
          <a href={`chatverse://i/${code}`} className="btn">Buka di ChatVerse</a>
        </p>
      </PageHero>
      <Sec id="belum" toc="Belum punya aplikasi" n="01" title="Belum punya aplikasinya?">
        <p>Pasang ChatVerse dulu dari halaman <Link to="/unduh" className="link">Unduh</Link>, lalu buka link undangan ini sekali lagi. Undangan tetap berlaku selama belum kedaluwarsa atau dicabut.</p>
        <p>Link undangan hanya membuka layar konfirmasi di aplikasi. Kamu tidak bergabung ke mana pun sebelum menekan tombol di sana.</p>
      </Sec>
    </div>
  );
}
