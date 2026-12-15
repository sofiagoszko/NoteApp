import { useId, type InputHTMLAttributes } from "react"
import { fieldClass } from "./fieldClass"

interface Props extends InputHTMLAttributes<HTMLInputElement> {
  label: string;
}

export default function FormField({ label, ...inputProps }: Props) {
  const id = useId();
  return (
    <div>
      <label htmlFor={id} className="block font-bold mb-1 text-dark">{label}</label>
      <input id={id} className={fieldClass} {...inputProps} />
    </div>
  )
}
