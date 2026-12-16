interface Props {
  loading: boolean;
  label: string;
  loadingLabel: string;
}

export default function SubmitButton({ loading, label, loadingLabel }: Props) {
  return (
    <button
      type="submit"
      disabled={loading}
      className="w-full py-3 rounded-xl font-bold text-base transition-all hover:scale-[1.02] hover:shadow-lg disabled:opacity-60 mt-2 text-white bg-primary hover:bg-primary-dark"
    >
      {loading ? loadingLabel : label}
    </button>
  )
}
