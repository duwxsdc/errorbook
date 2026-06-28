import { createBrowserRouter } from "react-router";
import { Layout } from "./components/Layout";
import { Home } from "./pages/Home";
import { Upload } from "./pages/Upload";
import { Detail } from "./pages/Detail";
import { Library } from "./pages/Library";
import { Review } from "./pages/Review";
import { Stats } from "./pages/Stats";
import { MySpace } from "./pages/MySpace";

export const router = createBrowserRouter([
  {
    path: "/",
    Component: Layout,
    children: [
      { index: true, Component: Home },
      { path: "library", Component: Library },
      { path: "review", Component: Review },
      { path: "stats", Component: Stats },
      { path: "myspace", Component: MySpace },
    ],
  },
  {
    path: "/upload",
    Component: Upload,
  },
  {
    path: "/detail/:id",
    Component: Detail,
  },
]);
