import { hueFor, initials } from '../ui';

/** Initials on a soft colour derived from the name, so each doctor is recognisable at a glance. */
export default function Avatar({ name, size = 56 }) {
  const hue = hueFor(name);
  return (
    <span
      className="avatar"
      aria-hidden="true"
      style={{
        width: size,
        height: size,
        fontSize: Math.round(size * 0.36),
        background: `hsl(${hue} 75% 90%)`,
        color: `hsl(${hue} 55% 24%)`,
      }}
    >
      {initials(name)}
    </span>
  );
}
