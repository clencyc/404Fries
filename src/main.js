import { createClient } from "@supabase/supabase-js";

const signupForm = document.querySelector("#early-access-form");
const formStatus = document.querySelector("#form-status");
const submitButton = signupForm.querySelector('button[type="submit"]');
const successDialog = document.querySelector("#success-dialog");

signupForm.addEventListener("submit", async (event) => {
  event.preventDefault();

  const supabaseUrl = import.meta.env.VITE_SUPABASE_URL?.replace(/\/+$/, "");
  const supabaseKey = import.meta.env.VITE_SUPABASE_PUBLISHABLE_KEY;

  if (!supabaseUrl || !supabaseKey) {
    formStatus.textContent = "Early access sign-up is not configured yet. Please try again later.";
    return;
  }

  submitButton.disabled = true;
  formStatus.textContent = "Submitting...";

  const formData = new FormData(signupForm);
  const submission = Object.fromEntries(formData.entries());

  try {
    const supabase = createClient(supabaseUrl, supabaseKey);
    const { error } = await supabase.from("early_access_signups").insert(submission);

    if (error) {
      console.error("Early access submission failed:", error);
      formStatus.textContent = "We couldn't submit your request. Please try again.";
      return;
    }

    signupForm.reset();
    formStatus.textContent = "Thanks! You're on the early access list.";
    successDialog.showModal();
  } catch (error) {
    console.error("Early access submission failed:", error);
    formStatus.textContent = "We couldn't reach the sign-up service. Please try again.";
  } finally {
    submitButton.disabled = false;
  }
});
