import type { ReactNode } from "react"
import { Link } from "react-router-dom"

interface Props {
  title: string;
  switchText: string;
  switchLabel: string;
  switchTo: string;
  panelText: string;
  panelSide: "left" | "right";
  children: ReactNode;
}

/** Estructura común de login y registro: formulario a un lado y panel de marca al otro. */
export default function AuthLayout({ title, switchText, switchLabel, switchTo, panelText, panelSide, children }: Props) {
  const right = panelSide === "right";
  return (
    <div className={`min-h-screen flex bg-bg ${right ? "flex-row-reverse" : ""}`}>
      <div className={`hidden lg:flex flex-col justify-between p-12 w-1/2 bg-dark ${right ? "text-right" : ""}`}>
        <Link to="/" className="font-black text-2xl text-accent">NoteApp</Link>
        <div>
          <p className="text-4xl font-extrabold text-white leading-tight">
            Tus ideas te <span className="text-secondary">esperan.</span>
          </p>
          <p className="mt-4 text-faint">{panelText}</p>
        </div>
      </div>

      <div className="flex-1 flex flex-col justify-center items-center px-8">
        <div className="w-full max-w-md">
          <Link to="/" className="lg:hidden block mb-8 font-black text-2xl text-dark">NoteApp</Link>
          <h2 className="text-3xl text-dark font-black mb-8">{title}</h2>
          <p className="mb-8 text-muted">
            {switchText}{" "}
            <Link to={switchTo} className="text-primary font-bold">{switchLabel}</Link>
          </p>
          {children}
        </div>
      </div>
    </div>
  )
}
